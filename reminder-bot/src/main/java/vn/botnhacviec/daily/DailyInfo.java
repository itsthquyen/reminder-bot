package vn.botnhacviec.daily;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Element;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.parser.ChatLanguage;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Thời tiết (Open-Meteo) và tiêu đề tin mới (RSS công khai của Dân trí). Không cần khóa API.
 * Chỉ gửi ra ngoài tọa độ hoặc tên nơi người dùng chọn. Nguồn lỗi thì bỏ qua phần đó.
 */
@Component
public class DailyInfo {
    private static final Logger log = LoggerFactory.getLogger(DailyInfo.class);
    private static final Duration CACHE = Duration.ofMinutes(20);
    private static final int MAX_FEED = 2_000_000;
    private static final Pattern COMMAND = Pattern.compile("^/(thoitiet|tintuc)(?: (.+))?$");
    private static final Pattern SET = Pattern.compile("^(?:doi|dat|chon) (?:noi xem )?thoi tiet (?:sang |thanh |o |tai |la )?(.+)$|^(?:doi|dat|chon) noi xem thoi tiet (?:sang |thanh |la )?(.+)$");
    private static final Pattern NEWS = Pattern.compile("^(?:cho (?:minh |toi )?(?:xem )?|doc |xem |co |hom nay |nay )*(?:tin tuc|tin moi|tin hot|tin nong|tin gi|tin (?:the thao|bong da|kinh te|kinh doanh|tai chinh|chung khoan|the gioi|quoc te|phap luat|giai tri|showbiz|cong nghe|suc khoe|giao duc|thoi su|chinh tri|trong nuoc)|bao|diem tin)(?: moi nhat| moi| nhat| hom nay| sang nay| nay| hot| khong| ko| di| cho (?:minh|toi)(?: nghe)?| nghe)*$"
            + "|^(?!.*\\b(?:nhac|ghi|luu|bat|tat|ban tin|gui|mai|luc|\\d+h\\d*)\\b).*\\b(?:tin tuc|tin nong|thoi su|tin moi nhat|diem bao)\\b.*$"
            + "|^(?:hom nay |nay )?(?:co )?(?:gi|chuyen gi|tin gi) (?:hot|moi|dang chu y)(?: hom nay| nay| khong| ko| the)*$");
    private static final Pattern TOPIC = Pattern.compile("\\b(the thao|bong da|kinh te|kinh doanh|tai chinh|chung khoan|the gioi|quoc te|phap luat|giai tri|showbiz|cong nghe|suc khoe|giao duc|thoi su|chinh tri|trong nuoc)\\b");
    /** Chủ đề → tên tệp RSS và tên hiện cho người dùng. */
    private static final Map<String, String[]> FEEDS = Map.ofEntries(feed("the thao", "the-thao", "thể thao"), feed("bong da", "the-thao", "thể thao"),
            feed("kinh te", "kinh-doanh", "kinh doanh"), feed("kinh doanh", "kinh-doanh", "kinh doanh"), feed("tai chinh", "kinh-doanh", "kinh doanh"), feed("chung khoan", "kinh-doanh", "kinh doanh"),
            feed("the gioi", "the-gioi", "thế giới"), feed("quoc te", "the-gioi", "thế giới"), feed("phap luat", "phap-luat", "pháp luật"), feed("giai tri", "giai-tri", "giải trí"), feed("showbiz", "giai-tri", "giải trí"),
            feed("cong nghe", "cong-nghe", "công nghệ"), feed("suc khoe", "suc-khoe", "sức khỏe"), feed("giao duc", "giao-duc", "giáo dục"),
            feed("thoi su", "thoi-su", "thời sự"), feed("chinh tri", "thoi-su", "thời sự"), feed("trong nuoc", "thoi-su", "thời sự"));

    private static Map.Entry<String, String[]> feed(String word, String file, String name) { return Map.entry(word, new String[]{file, name}); }
    /** Dấu hiệu hỏi thời tiết. "mua" không dấu có thể là mua hàng nên chỉ nhận chữ "mưa" có dấu hoặc cụm rất rõ. */
    private static final Pattern WEATHER = Pattern.compile("(?iuU)thời tiết|thoi tiet|dự báo|\\b(?:có|sẽ|bị|lại) (?:mưa|nắng|bão)\\b|\\bmưa (?:không|ko|k|hông|to)\\b|(?:trời|troi) .*(?:sao|thế nào|the nao|lạnh|nóng|nắng|mưa|đẹp|độ)"
            + "|\\b(?:lạnh|nóng|nắng) (?:không|ko|lắm không)|bao nhiêu độ|bao nhieu do|mấy độ|(?:mang|cầm|đem) (?:theo )?(?:ô|dù|áo mưa)\\b|^(?:mai|hom nay|nay|chieu nay|toi nay) co mua (?:khong|ko|k)$"
            + "|nhiệt độ|khí hậu|khả năng mưa|\\bngoài trời\\b|\\b(?:có|sẽ) .*\\btuyết\\b");
    /** "có cần mang áo khoác không": chỉ là hỏi thời tiết khi đây là câu hỏi. */
    private static final Pattern GEAR = Pattern.compile("(?iuU)\\b(?:cần|nên|phải|khỏi)(?: có| phải)?(?: mang| mặc| đem| cầm| dùng| bôi| đeo)?(?: theo)?(?: cái)? (?:ô|dù|áo mưa|áo khoác|áo ấm|áo len|kem chống nắng|kính râm)\\b.*(?:\\b(?:không|ko|k|hông|chưa)|\\?)$");
    /** Tên nơi có chữ trùng từ chỉ thời gian hoặc con số. */
    private static final Pattern TRICKY_PLACE = Pattern.compile("(?iuU)\\b(Mai Châu|Ba Vì|Ba Bể|Ba Đình|Ba Tri|Bảy Núi|Hai Bà Trưng|Năm Căn)\\b");
    private static final Pattern NOT_WEATHER = Pattern.compile("(?iuU)nhắc|nhac |\\bghi\\b|lưu|luu |note|bản tin|\\d ?(?:k|tr|đ|triệu|nghìn)\\b|nước|sốt|tủ lạnh|máy lạnh|điều hòa|cơ thể|\\blò\\b|(?:bật|mở|tắt|tăng|giảm|chỉnh|đặt) nhiệt độ");
    private static final Pattern WORDS = Pattern.compile("(?iuU)\\b(?:thời tiết|thoi tiet|dự báo|trời|troi|hôm nay|hom nay|ngày mai|ngay mai|mai|mốt|ngày kia|ngay kia|cuối tuần|cuoi tuan|tuần này|tuan nay|tuần tới|sáng|chiều|tối|trưa|đêm|nay|này|sao|thế nào|the nao|ra sao|như nào|bao nhiêu độ|bao nhieu do|mấy độ|có|co|sẽ|bị|lại|cần|phải|nên|mưa|mua|nắng|lạnh|nóng|bão|đẹp|lắm|không|khong|ko|k|hông|mang|cầm|đem|theo|ô|dù|áo mưa|đi|ở|tại|o|tai|ngoài|xem|cho|mình|tôi|tui|biết|ta|nhỉ|nhé|là|gì|thì|thứ \\p{L}+|thứ \\d|chủ nhật|hai|ba|tư|năm|sáu|bảy|to|nhiều|như|hiện|hiện tại|hiện nay|bây giờ|giờ|lúc|vào|của|ngay|trong|tuần|tới|sau|nữa|lát|buổi|ngày|nhiệt độ|khí hậu|điều kiện|khả năng|phải không|hay|hơn|làm ơn|vui lòng|hãy|kiểm tra|báo cáo|nói|bên|mặc|dùng|bôi|đeo|áo khoác|áo ấm|áo len|kem chống nắng|kính râm|thấy|tuyết|nào|đang|rơi|nơi|đây|chi tiết|tóm tắt|hỏi|được|bạn|bot|nhé|ạ|vậy|thế|giúp|tháng|cả|mấy|những|các|ẩm|ướt|mát|ấm|rét|âm u|u ám)\\b");

    record Place(String name, double lat, double lon) {}
    private static final Place DEFAULT = new Place("Hà Nội", 21.0285, 105.8542);
    public record Headline(String title, String link) {}
    private record Cached<T>(T value, Instant until) {}

    private final RestClient http;
    private final JdbcTemplate db;
    private final TimeProvider time;
    private final boolean enabled;
    private final String weatherUrl, geocodeUrl, newsUrl;
    private final Map<String, Cached<Map<String, Object>>> weather = new ConcurrentHashMap<>();
    private final Map<String, Cached<List<Headline>>> news = new ConcurrentHashMap<>();

    @Autowired
    DailyInfo(RestClient.Builder builder, JdbcTemplate db, TimeProvider time,
              @Value("${app.daily.enabled:true}") boolean enabled,
              @Value("${app.daily.weather-url:https://api.open-meteo.com/v1/forecast}") String weatherUrl,
              @Value("${app.daily.geocode-url:https://geocoding-api.open-meteo.com/v1/search}") String geocodeUrl,
              @Value("${app.daily.news-url:https://dantri.com.vn/rss/home.rss}") String newsUrl) {
        this(withTimeouts(builder).build(), db, time, enabled, weatherUrl, geocodeUrl, newsUrl);
    }

    DailyInfo(RestClient http, JdbcTemplate db, TimeProvider time, boolean enabled,
              String weatherUrl, String geocodeUrl, String newsUrl) {
        this.http = http;
        this.db = db;
        this.time = time;
        this.enabled = enabled;
        this.weatherUrl = weatherUrl;
        this.geocodeUrl = geocodeUrl;
        this.newsUrl = newsUrl;
    }

    private static RestClient.Builder withTimeouts(RestClient.Builder builder) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(8));
        return builder.clone().requestFactory(factory);
    }

    /** Trả lời nếu tin nhắn hỏi thời tiết, tin tức hoặc đổi nơi xem. Empty = không phải việc của phần này. */
    public Optional<String> reply(long userId, ZoneId zone, String text) {
        text = vn.botnhacviec.parser.TextNormalizer.nfc(text);
        String clean = text.strip().replaceFirst("[?!.]+$", "").strip();
        String f = ChatLanguage.fold(clean);
        if (f.length() > 90) return Optional.empty();
        var command = COMMAND.matcher(f);
        var set = SET.matcher(f);
        // "bất kỳ", "tất cả" bỏ dấu trùng "bật", "tắt"
        boolean news = NEWS.matcher(ChatLanguage.fold(clean.replaceAll("(?iuU)\\b(?:bất kỳ|bất cứ|tất cả)\\b", " ").replaceAll("\\s+", " "))).matches();
        boolean asks = (WEATHER.matcher(clean).find() || GEAR.matcher(text.strip()).find()) && !NOT_WEATHER.matcher(clean).find();
        if (command.matches()) {
            if (!enabled) return Optional.of("Phần thời tiết và tin tức đang tắt.");
            if (command.group(1).equals("tintuc")) news = true;
            else if (command.group(2) != null) return Optional.of(choose(userId, zone, command.group(2)));
            else return Optional.of(today(userId, zone));
        }
        if (!news && !set.matches() && !asks) return Optional.empty();
        if (!enabled) return Optional.of("Phần thời tiết và tin tức đang tắt.");
        if (set.matches()) return Optional.of(choose(userId, zone, set.group(1) != null ? set.group(1) : set.group(2)));
        if (news) {
            var topic = TOPIC.matcher(f);
            String[] feed = topic.find() ? FEEDS.get(topic.group(1)) : null;
            // Chỉ nguồn mặc định có tệp riêng cho từng chủ đề
            boolean byTopic = feed != null && newsUrl.endsWith("/home.rss");
            String section = byTopic ? newsSection(5, newsUrl.replaceFirst("home\\.rss$", feed[0] + ".rss"), "Tin " + feed[1]) : newsSection(5);
            return Optional.of(section.isEmpty() ? "Chưa lấy được tin lúc này. Bạn thử lại sau nhé."
                    : section + (feed != null && !byTopic ? "\nMình chưa lọc được tin theo chủ đề này, đây là tin mới chung." : ""));
        }
        // Phần còn lại sau khi bỏ các từ hỏi thời tiết là tên nơi, ví dụ "cuối tuần đi Đà Lạt thời tiết sao"
        String where = WORDS.matcher(clean).replaceAll(" ").replaceAll("[^\\p{L} ]", " ").replaceAll("\\s+", " ").strip();
        var tricky = TRICKY_PLACE.matcher(clean);
        if (tricky.find()) where = tricky.group(1);
        Place place = place(userId);
        if (where.length() >= 2) {
            boolean named = tricky.reset().find() || where.chars().anyMatch(Character::isUpperCase) || f.matches(".*\\b(?:o|tai|di)\\b.*|.*thoi tiet .+");
            if (!named || where.length() > 40) return Optional.empty();
            Place found = find(where);
            if (found == null) return Optional.of("Mình không tìm thấy nơi “" + where + "”. Thử tên tỉnh hoặc thành phố, ví dụ “thời tiết Đà Lạt”.");
            place = found;
        }
        LocalDate today = time.nowIn(zone).toLocalDate();
        LocalDate from = today, to = today;
        if (f.matches(".*\\b(?:ngay kia|ngay mot)\\b.*") || clean.matches("(?iuU).*\\bmốt\\b.*")) from = to = today.plusDays(2);
        else if (f.matches(".*\\bmai\\b.*")) from = to = today.plusDays(1);
        else if (dated(f, today) != null) from = to = dated(f, today);
        else if (f.contains("cuoi tuan")) {
            from = today.getDayOfWeek() == DayOfWeek.SUNDAY ? today : today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            to = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        } else {
            var wd = Pattern.compile("\\bthu ([2-7]|hai|ba|tu|nam|sau|bay)\\b|\\b(chu nhat|cn)\\b").matcher(f);
            if (wd.find()) {
                int d = wd.group(2) != null ? 7 : wd.group(1).matches("\\d") ? Integer.parseInt(wd.group(1)) - 1 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(1)) + 1;
                from = to = f.matches(".*\\btuan (?:sau|toi)\\b.*") ? today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                        : today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
            } else if (f.matches(".*\\b(?:tuan|may ngay toi)\\b.*")) to = today.plusDays(6);
        }
        if (from.isBefore(today) || from.isAfter(today.plusDays(6))) return Optional.of("Mình chỉ xem được dự báo trong 7 ngày tới, từ hôm nay đến "
                + today.plusDays(6).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")) + ".");
        if (from.equals(today) && to.equals(today)) return Optional.of(where.length() < 2 ? today(userId, zone) : orSorry(now(place, zone)));
        return Optional.of(orSorry(days(place, zone, today, from, to)));
    }

    private static LocalDate dated(String f, LocalDate today) {
        var m = Pattern.compile("\\b(?:ngay )?(\\d{1,2})(?:/| thang )(\\d{1,2})\\b").matcher(f);
        if (!m.find()) return null;
        try {
            var day = LocalDate.of(today.getYear(), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            return day.isBefore(today) ? day.plusYears(1) : day;
        } catch (java.time.DateTimeException e) { return null; }
    }

    private static String orSorry(String section) {
        return section.isEmpty() ? "Chưa lấy được thời tiết lúc này. Bạn thử lại sau nhé." : section;
    }

    private String today(long userId, ZoneId zone) {
        String section = weatherSection(userId, zone);
        return section.isEmpty() ? orSorry(section) : section + "\nĐổi nơi xem: /thoitiet Đà Nẵng";
    }

    /** Phần thêm vào bản tin sáng. Chuỗi rỗng nếu tắt hoặc nguồn lỗi. */
    public String morning(long userId, ZoneId zone) {
        if (!enabled) return "";
        var parts = new ArrayList<String>();
        String w = weatherSection(userId, zone);
        if (!w.isEmpty()) parts.add(w);
        String n = newsSection(5);
        if (!n.isEmpty()) parts.add(n);
        return String.join("\n\n", parts);
    }

    private Place place(long userId) {
        var rows = db.query("select place_name,place_lat,place_lon from app_user where id=? and place_name is not null",
                (rs, i) -> new Place(rs.getString(1), rs.getDouble(2), rs.getDouble(3)), userId);
        return rows.isEmpty() ? DEFAULT : rows.getFirst();
    }

    private Place find(String typed) {
        String name = ChatLanguage.fold(typed);
        String search = name.matches("(?:tp ?)?(?:hcm|ho chi minh)|sai ?gon|tphcm") ? "Ho Chi Minh" : typed.strip();
        try {
            Map<String, Object> body = http.get().uri(geocodeUrl + "?name={n}&count=5&language=vi", search)
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            var results = body == null ? null : (List<?>) body.get("results");
            if (results == null || results.isEmpty()) return null;
            Map<?, ?> found = (Map<?, ?>) results.stream().filter(r -> "VN".equals(((Map<?, ?>) r).get("country_code")))
                    .map(r -> (Object) r).findFirst().orElse(results.getFirst());
            return new Place(String.valueOf(found.get("name")), ((Number) found.get("latitude")).doubleValue(),
                    ((Number) found.get("longitude")).doubleValue());
        } catch (RuntimeException e) {
            log.warn("Không tìm được nơi xem thời tiết: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private String choose(long userId, ZoneId zone, String typed) {
        if (typed.strip().length() > 60) return "Tên nơi dài quá. Ví dụ: /thoitiet Đà Nẵng";
        Place p = find(typed);
        if (p == null) return "Mình không tìm thấy nơi này. Thử tên tỉnh hoặc thành phố, ví dụ: /thoitiet Đà Nẵng";
        db.update("update app_user set place_name=?,place_lat=?,place_lon=? where id=?", p.name(), p.lat(), p.lon(), userId);
        String section = weatherSection(userId, zone);
        return "Đã chọn " + p.name() + " để xem thời tiết." + (section.isEmpty() ? "" : "\n" + section);
    }

    private String weatherSection(long userId, ZoneId zone) { return now(place(userId), zone); }

    /** Dự báo 7 ngày của một nơi, giữ lại 20 phút. Null nếu nguồn lỗi. */
    private Map<String, Object> forecast(Place p, ZoneId zone) {
        String key = p.lat() + "," + p.lon() + "," + zone;
        var hit = weather.get(key);
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            Map<String, Object> body = http.get().uri(weatherUrl + "?latitude={a}&longitude={o}&current=temperature_2m"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                            + "&timezone={z}&forecast_days=7", p.lat(), p.lon(), zone.getId())
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (body == null || !(body.get("daily") instanceof Map<?, ?>)) return null;
            if (weather.size() > 500) weather.clear();
            weather.put(key, new Cached<>(body, time.now().plus(CACHE)));
            return body;
        } catch (RuntimeException e) {
            log.warn("Không lấy được thời tiết: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private String now(Place p, ZoneId zone) {
        var body = forecast(p, zone);
        if (body == null) return "";
        try {
            var daily = (Map<?, ?>) body.get("daily");
            var out = new StringBuilder("🌤 Thời tiết ").append(p.name()).append(": ").append(sky(((Number) first(daily, "weather_code")).intValue()))
                    .append("\nBây giờ ").append(degrees(((Map<?, ?>) body.get("current")).get("temperature_2m")))
                    .append(" · cả ngày ").append(degrees(first(daily, "temperature_2m_min")))
                    .append(" đến ").append(degrees(first(daily, "temperature_2m_max")));
            if (first(daily, "precipitation_probability_max") instanceof Number rain) {
                out.append("\nKhả năng mưa ").append(rain.intValue()).append('%');
                if (rain.intValue() >= 50) out.append(" · nhớ mang áo mưa");
            }
            return out.toString();
        } catch (RuntimeException e) {
            log.warn("Dữ liệu thời tiết không đúng dạng: {}", e.getClass().getSimpleName());
            return "";
        }
    }

    private String days(Place p, ZoneId zone, LocalDate today, LocalDate from, LocalDate to) {
        var body = forecast(p, zone);
        if (body == null) return "";
        try {
            var daily = (Map<?, ?>) body.get("daily");
            var codes = (List<?>) daily.get("weather_code");
            var out = new StringBuilder("🌤 Thời tiết ").append(p.name());
            int shown = 0;
            for (var d = from; !d.isAfter(to); d = d.plusDays(1)) {
                int i = (int) java.time.temporal.ChronoUnit.DAYS.between(today, d);
                if (i < 0 || i >= codes.size()) continue;
                Object rain = ((List<?>) daily.get("precipitation_probability_max")).get(i);
                out.append("\n").append(vn.botnhacviec.common.VnFormat.dayName(d.getDayOfWeek())).append(d.format(java.time.format.DateTimeFormatter.ofPattern(" dd/MM")))
                        .append(": ").append(sky(((Number) codes.get(i)).intValue()))
                        .append(", ").append(degrees(((List<?>) daily.get("temperature_2m_min")).get(i))).append(" đến ").append(degrees(((List<?>) daily.get("temperature_2m_max")).get(i)));
                if (rain instanceof Number n) out.append(", khả năng mưa ").append(n.intValue()).append('%');
                shown++;
            }
            return shown == 0 ? "" : out.toString();
        } catch (RuntimeException e) {
            log.warn("Dữ liệu thời tiết không đúng dạng: {}", e.getClass().getSimpleName());
            return "";
        }
    }

    private static Object first(Map<?, ?> daily, String key) {
        return ((List<?>) daily.get(key)).getFirst();
    }

    private static String degrees(Object value) {
        return Math.round(((Number) value).doubleValue()) + "°C";
    }

    /** Mã thời tiết WMO mà Open-Meteo trả về. */
    static String sky(int code) {
        if (code == 0) return "trời quang";
        if (code <= 2) return "ít mây";
        if (code == 3) return "nhiều mây";
        if (code == 45 || code == 48) return "sương mù";
        if (code >= 51 && code <= 57) return "mưa phùn";
        if (code >= 61 && code <= 67) return "có mưa";
        if (code >= 71 && code <= 77) return "có tuyết";
        if (code >= 80 && code <= 82) return "mưa rào";
        if (code >= 95) return "có dông";
        return "thời tiết thay đổi";
    }

    private String newsSection(int count) { return newsSection(count, newsUrl, "Tin mới"); }

    private String newsSection(int count, String url, String title) {
        var headlines = headlines(url);
        if (headlines.isEmpty()) return "";
        var out = new StringBuilder("📰 ").append(title).append(" (Dân trí)");
        headlines.stream().limit(count).forEach(h -> out.append("\n• ").append(h.title()).append('\n').append(h.link()));
        return out.toString();
    }

    private List<Headline> headlines(String url) {
        var hit = news.get(url);
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            byte[] xml = http.get().uri(url).exchange((req, res) -> {
                if (!res.getStatusCode().is2xxSuccessful()) return null;
                byte[] data = res.getBody().readNBytes(MAX_FEED + 1);
                return data.length > MAX_FEED ? null : data;
            });
            if (xml == null) return List.of();
            var list = parse(xml);
            if (!list.isEmpty()) news.put(url, new Cached<>(list, time.now().plus(CACHE)));
            return list;
        } catch (Exception e) {
            log.warn("Không lấy được tin: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    static List<Headline> parse(byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        // Không cho DTD hay thực thể ngoài: dữ liệu đến từ máy chủ khác
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        var doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        var items = doc.getElementsByTagName("item");
        var out = new ArrayList<Headline>();
        for (int i = 0; i < items.getLength() && out.size() < 10; i++) {
            var item = (Element) items.item(i);
            String title = child(item, "title"), link = child(item, "link");
            if (!title.isEmpty() && link.startsWith("https://"))
                out.add(new Headline(title.length() > 160 ? title.substring(0, 159) + "…" : title, link));
        }
        return List.copyOf(out);
    }

    private static String child(Element item, String tag) {
        var nodes = item.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().replaceAll("\\s+", " ").strip();
    }
}
