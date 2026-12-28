package vn.botnhacviec.linkdigest.utils;

import org.springframework.web.util.HtmlUtils;
import vn.botnhacviec.linkdigest.constants.LinkConstants;
import vn.botnhacviec.linkdigest.dto.PageContent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;

import static vn.botnhacviec.linkdigest.constants.LinkPatterns.*;

/** Lấy tiêu đề, tác giả, ngày đăng và các đoạn chữ từ HTML. */
public final class PageReader {

    private static final int MIN_PARAGRAPH = 20;

    private PageReader() {
    }

    public static PageContent html(String url, String html) {
        var meta = meta(html);
        String body = HIDDEN.matcher(html).replaceAll(" ");
        Matcher title = TITLE.matcher(html);
        String name = first(meta, "og:title", "twitter:title");
        if (name.isEmpty() && title.find()) name = text(title.group(1));
        var paragraphs = new ArrayList<String>();
        Matcher block = BLOCK.matcher(body);
        while (block.find() && paragraphs.size() < LinkConstants.MAX_PARAGRAPHS) {
            String text = text(block.group(2));
            if (text.length() >= MIN_PARAGRAPH && !paragraphs.contains(text)) paragraphs.add(text);
        }
        return new PageContent(url, name, first(meta, "og:description", "description", "twitter:description"), first(meta, "author", "article:author", "byl"),
                first(meta, "article:published_time", "datepublished", "pubdate", "date"), paragraphs);
    }

    public static PageContent plain(String url, String title, String text) {
        return new PageContent(url, title, "", "", "", List.of(text.split("\\R+")).stream().map(String::strip)
                .filter(p -> p.length() >= MIN_PARAGRAPH).limit(LinkConstants.MAX_PARAGRAPHS).toList());
    }

    private static String text(String html) {
        return SPACES.matcher(HtmlUtils.htmlUnescape(TAG.matcher(html).replaceAll(" "))).replaceAll(" ").strip();
    }

    private static Map<String, String> meta(String html) {
        var out = new HashMap<String, String>();
        Matcher tag = META.matcher(html);
        while (tag.find()) {
            String key = null;
            String content = null;
            Matcher attribute = ATTRIBUTE.matcher(tag.group());
            while (attribute.find()) {
                String value = attribute.group(2) != null ? attribute.group(2) : attribute.group(3) != null ? attribute.group(3) : attribute.group(4);
                if (attribute.group(1).equalsIgnoreCase("content")) content = value;
                else if (!attribute.group(1).equalsIgnoreCase("charset")) key = value.toLowerCase(Locale.ROOT);
            }
            if (key != null && content != null && !content.isBlank()) out.putIfAbsent(key, text(content));
        }
        return out;
    }

    private static String first(Map<String, String> meta, String... keys) {
        for (String key : keys) if (meta.containsKey(key)) return meta.get(key);
        return "";
    }
}
