package vn.botnhacviec.newswatch.utils;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;
import vn.botnhacviec.newswatch.dto.NewsItem;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;

/** Đọc RSS, Atom, sơ đồ trang, trang danh sách và danh sách model thành các bài. Nội dung lạ chỉ là dữ liệu. */
public final class NewsReader {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter PAGE_DAY = DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.ENGLISH);

    private NewsReader() {
    }

    /** @throws Exception khi nội dung không đúng dạng; người gọi coi như nguồn hỏng */
    public static List<NewsItem> read(NewsSource source, byte[] body) throws Exception {
        List<NewsItem> all = switch (source.format()) {
            case FEED -> feed(body);
            case SITEMAP -> sitemap(source, body);
            case NEWS_SITEMAP -> newsSitemap(source, body);
            case LINKS -> links(source, body);
            case MODELS -> models(body);
            case HACKER_NEWS -> hackerNews(body);
        };
        Map<String, NewsItem> unique = new LinkedHashMap<>();
        for (var item : all) {
            if (item.link().startsWith("https://") && item.link().length() <= NewsWatchConstants.MAX_LINK) unique.putIfAbsent(item.link(), item);
        }
        return List.copyOf(unique.values());
    }

    private static Element parse(byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        // Không cho DTD hay thực thể ngoài: dữ liệu đến từ máy chủ khác
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
    }

    private static List<NewsItem> feed(byte[] xml) throws Exception {
        Element root = parse(xml);
        boolean atom = root.getElementsByTagName("entry").getLength() > 0;
        var nodes = root.getElementsByTagName(atom ? "entry" : "item");
        List<NewsItem> out = new ArrayList<>();
        for (int i = 0; i < nodes.getLength() && out.size() < NewsWatchConstants.MAX_ARTICLES; i++) {
            var node = (Element) nodes.item(i);
            String title = clean(child(node, "title"), NewsWatchConstants.MAX_TITLE);
            String link = atom ? atomLink(node) : child(node, "link").strip();
            if (title.isEmpty() || link.isEmpty()) continue;
            String about = intro(first(child(node, "description"), child(node, "summary")));
            String at = first(child(node, "pubDate"), child(node, "published"), child(node, "updated"), child(node, "dc:date"));
            out.add(new NewsItem(link, title, about, date(at)));
        }
        return out;
    }

    private static List<NewsItem> sitemap(NewsSource source, byte[] xml) throws Exception {
        var nodes = parse(xml).getElementsByTagName("url");
        List<NewsItem> out = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            var node = (Element) nodes.item(i);
            String link = child(node, "loc").strip();
            if (source.owns(link)) out.add(new NewsItem(link, null, null, date(child(node, "lastmod"))));
        }
        return out;
    }

    /** Chuyên mục ít bài có thể trống, nhưng cả danh sách mà trống thì trang đã đổi dạng. */
    private static List<NewsItem> newsSitemap(NewsSource source, byte[] xml) throws Exception {
        var nodes = parse(xml).getElementsByTagName("url");
        if (nodes.getLength() == 0) throw new IllegalArgumentException();
        List<NewsItem> out = new ArrayList<>();
        for (int i = 0; i < nodes.getLength() && out.size() < NewsWatchConstants.MAX_ARTICLES; i++) {
            var node = (Element) nodes.item(i);
            String link = child(node, "loc").strip(), title = clean(inside(node, "news:title"), NewsWatchConstants.MAX_TITLE);
            if (source.owns(link) && !title.isEmpty()) out.add(new NewsItem(link, title, null, date(inside(node, "news:publication_date"))));
        }
        return out;
    }

    private static String inside(Element parent, String tag) {
        var found = parent.getElementsByTagName(tag);
        return found.getLength() == 0 ? "" : found.item(0).getTextContent();
    }

    private static List<NewsItem> links(NewsSource source, byte[] html) {
        var match = NewsWordPatterns.HREF.matcher(new String(html, StandardCharsets.UTF_8));
        URI base = URI.create(source.url());
        List<NewsItem> out = new ArrayList<>();
        while (match.find()) {
            try {
                String link = base.resolve(match.group(1)).toString();
                if (source.owns(link)) out.add(new NewsItem(link, null, null, null));
            } catch (IllegalArgumentException e) {
                // liên kết viết sai trong trang, bỏ qua
            }
        }
        return out;
    }

    /** Bản biến thể như “tên:free” là cùng một model nên bỏ. */
    private static List<NewsItem> models(byte[] json) {
        List<NewsItem> out = new ArrayList<>();
        for (var model : JSON.readTree(json).path("data")) {
            String id = model.path("id").asString("");
            if (id.isEmpty() || id.contains(":")) continue;
            long created = model.path("created").asLong(0);
            out.add(new NewsItem("https://openrouter.ai/" + id, clean(model.path("name").asString(id), NewsWatchConstants.MAX_TITLE),
                    clean(model.path("description").asString(""), NewsWatchConstants.MAX_EXCERPT), created == 0 ? null : Instant.ofEpochSecond(created)));
        }
        return out;
    }

    /** Bài hỏi đáp không có đường dẫn ngoài thì dẫn tới trang thảo luận. */
    private static List<NewsItem> hackerNews(byte[] json) {
        List<NewsItem> out = new ArrayList<>();
        for (var hit : JSON.readTree(json).path("hits")) {
            String title = clean(hit.path("title").asString(""), NewsWatchConstants.MAX_TITLE), link = hit.path("url").asString("");
            if (!link.startsWith("https://")) link = "https://news.ycombinator.com/item?id=" + hit.path("objectID").asString("");
            if (!title.isEmpty()) out.add(new NewsItem(link, title, "", date(hit.path("created_at").asString(""))));
        }
        return out;
    }

    /** Tiêu đề và mô tả của một trang bài, dùng khi nguồn chỉ cho đường dẫn. */
    public static NewsItem page(NewsItem bare, byte[] html) {
        String text = new String(html, StandardCharsets.UTF_8);
        var title = NewsWordPatterns.PAGE_TITLE.matcher(text);
        if (!title.find()) return null;
        String shown = clean(title.group(1) == null ? title.group(2) : title.group(1), NewsWatchConstants.MAX_TITLE);
        shown = NewsWordPatterns.SITE_SUFFIX.matcher(shown).replaceFirst("");
        var about = NewsWordPatterns.PAGE_ABOUT.matcher(text);
        if (shown.isBlank()) return null;
        return new NewsItem(bare.link(), shown, about.find() ? intro(about.group(1)) : "", bare.at() == null ? pageDate(text) : bare.at());
    }

    /** Giữa ngày đăng theo giờ UTC, để bài vừa ra hôm nay không bị coi là cũ. Null khi trang không ghi ngày. */
    private static Instant pageDate(String html) {
        var machine = NewsWordPatterns.PAGE_DATE.matcher(html);
        var words = NewsWordPatterns.PAGE_DATE_WORDS.matcher(html);
        try {
            LocalDate day = machine.find() ? LocalDate.parse(machine.group(1)) : words.find() ? LocalDate.parse(words.group(1), PAGE_DAY) : null;
            return day == null ? null : day.atTime(LocalTime.NOON).toInstant(ZoneOffset.UTC);
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static String atomLink(Element entry) {
        var links = entry.getElementsByTagName("link");
        String any = "";
        for (int i = 0; i < links.getLength(); i++) {
            var link = (Element) links.item(i);
            String rel = link.getAttribute("rel");
            if (rel.isEmpty() || rel.equals("alternate")) return link.getAttribute("href");
            any = link.getAttribute("href");
        }
        return any;
    }

    /** Chỉ con trực tiếp: thẻ title trong ảnh đính kèm không phải tiêu đề bài. */
    private static String child(Element parent, String tag) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling())
            if (node instanceof Element e && e.getTagName().equals(tag)) return e.getTextContent();
        return "";
    }

    private static String first(String... values) {
        for (String value : values) if (!value.isBlank()) return value;
        return "";
    }

    /** Đoạn giới thiệu, bỏ tên báo ở đầu. */
    private static String intro(String text) {
        return NewsWordPatterns.PAPER_PREFIX.matcher(clean(text, NewsWatchConstants.MAX_EXCERPT)).replaceFirst("");
    }

    private static String clean(String text, int max) {
        String plain = org.springframework.web.util.HtmlUtils.htmlUnescape(NewsWordPatterns.TAGS.matcher(text).replaceAll(" ").replace("&apos;", "'"));
        plain = NewsWordPatterns.SPACES.matcher(NewsWordPatterns.TAGS.matcher(plain).replaceAll(" ")).replaceAll(" ").strip();
        return plain.length() <= max ? plain : plain.substring(0, max - 1) + "…";
    }

    /** Mỗi báo ghi ngày một kiểu: thiếu số ở múi giờ, năm hai số, hoặc tháng đứng trước ngày. Đọc không được thì trả null. */
    static Instant date(String text) {
        String value = NewsWordPatterns.ODD_SPACES.matcher(text).replaceAll(" ").strip();
        try {
            var rss = NewsWordPatterns.RSS_DATE.matcher(value);
            if (rss.find()) return rssDate(rss);
            var american = NewsWordPatterns.US_DATE.matcher(value);
            if (american.matches()) return americanDate(american);
            return value.isEmpty() ? null : OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static Instant rssDate(Matcher m) {
        int year = Integer.parseInt(m.group(3));
        var day = LocalDate.of(year < 100 ? 2000 + year : year, Month.from(MONTH.parse(m.group(2))), Integer.parseInt(m.group(1)));
        // Phần phút của múi giờ phải cùng dấu với phần giờ
        int hours = number(m, 7), minutes = hours < 0 ? -number(m, 8) : number(m, 8);
        var offset = ZoneOffset.ofHoursMinutes(hours, minutes);
        return day.atTime(number(m, 4), number(m, 5), number(m, 6)).toInstant(offset);
    }

    /** Tuổi Trẻ không ghi múi giờ, giờ trong đó là giờ Việt Nam. */
    private static Instant americanDate(Matcher m) {
        int hour = number(m, 4) % 12 + (m.group(7).equals("P") ? 12 : 0);
        return LocalDate.of(number(m, 3), number(m, 1), number(m, 2)).atTime(hour, number(m, 5), number(m, 6)).atZone(VIETNAM).toInstant();
    }

    private static int number(Matcher m, int group) {
        return m.group(group) == null ? 0 : Integer.parseInt(m.group(group));
    }
}
