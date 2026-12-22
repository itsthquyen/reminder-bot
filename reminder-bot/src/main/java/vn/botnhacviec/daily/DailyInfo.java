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
import java.time.Duration;
import java.time.Instant;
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
    private static final Pattern ASK = Pattern.compile("^(?:(/thoitiet)(?: (.+))?|(?:xem )?thoi tiet(?: hom nay| nay)?(?: the nao)?"
            + "|(?:hom )?nay (?:bao nhieu do|troi the nao)|/tintuc|(?:xem )?tin tuc(?: hom nay| moi)?|(?:hom )?nay co (?:tin gi|tin tuc gi)(?: moi)?(?: khong)?)$");
    private static final Pattern SET = Pattern.compile("^(?:doi |dat |chon )?(?:noi xem )?thoi tiet (?:o|tai) (.+)$");

    record Place(String name, double lat, double lon) {}
    private static final Place DEFAULT = new Place("Hà Nội", 21.0285, 105.8542);
    public record Headline(String title, String link) {}
    private record Cached<T>(T value, Instant until) {}

    private final RestClient http;
    private final JdbcTemplate db;
    private final TimeProvider time;
    private final boolean enabled;
    private final String weatherUrl, geocodeUrl, newsUrl;
    private final Map<String, Cached<String>> weather = new ConcurrentHashMap<>();
    private volatile Cached<List<Headline>> news;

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
        String f = ChatLanguage.fold(text).replaceFirst("[?!.]+$", "").strip();
        var set = SET.matcher(f);
        boolean change = set.matches();
        var ask = ASK.matcher(f);
        if (!change && !ask.matches()) return Optional.empty();
        if (!enabled) return Optional.of("Phần thời tiết và tin tức đang tắt.");
        if (change) return Optional.of(choose(userId, zone, set.group(1)));
        if (ask.group(2) != null) return Optional.of(choose(userId, zone, ask.group(2)));
        if (f.contains("tintuc") || f.contains("tin ")) {
            String section = newsSection(5);
            return Optional.of(section.isEmpty() ? "Chưa lấy được tin lúc này. Bạn thử lại sau nhé." : section);
        }
        String section = weatherSection(userId, zone);
        return Optional.of(section.isEmpty() ? "Chưa lấy được thời tiết lúc này. Bạn thử lại sau nhé."
                : section + "\nĐổi nơi xem: /thoitiet Đà Nẵng");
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

    private String choose(long userId, ZoneId zone, String typed) {
        String name = typed.strip();
        if (name.length() > 60) return "Tên nơi dài quá. Ví dụ: /thoitiet Đà Nẵng";
        String search = name.matches("(?:tp ?)?(?:hcm|ho chi minh)|sai ?gon") ? "Ho Chi Minh" : name;
        try {
            Map<String, Object> body = http.get().uri(geocodeUrl + "?name={n}&count=5&language=vi", search)
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            var results = body == null ? null : (List<?>) body.get("results");
            if (results == null || results.isEmpty())
                return "Mình không tìm thấy nơi này. Thử tên tỉnh hoặc thành phố, ví dụ: /thoitiet Đà Nẵng";
            Map<?, ?> found = (Map<?, ?>) results.stream().filter(r -> "VN".equals(((Map<?, ?>) r).get("country_code")))
                    .map(r -> (Object) r).findFirst().orElse(results.getFirst());
            var p = new Place(String.valueOf(found.get("name")), ((Number) found.get("latitude")).doubleValue(),
                    ((Number) found.get("longitude")).doubleValue());
            db.update("update app_user set place_name=?,place_lat=?,place_lon=? where id=?", p.name(), p.lat(), p.lon(), userId);
            String section = weatherSection(userId, zone);
            return "Đã chọn " + p.name() + " để xem thời tiết." + (section.isEmpty() ? "" : "\n" + section);
        } catch (RuntimeException e) {
            log.warn("Không tìm được nơi xem thời tiết: {}", e.getClass().getSimpleName());
            return "Chưa tìm được nơi lúc này. Bạn thử lại sau nhé.";
        }
    }

    private String weatherSection(long userId, ZoneId zone) {
        Place p = place(userId);
        String key = p.lat() + "," + p.lon() + "," + zone;
        var hit = weather.get(key);
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            Map<String, Object> body = http.get().uri(weatherUrl + "?latitude={a}&longitude={o}&current=temperature_2m"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                            + "&timezone={z}&forecast_days=1", p.lat(), p.lon(), zone.getId())
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            var daily = (Map<?, ?>) body.get("daily");
            var current = (Map<?, ?>) body.get("current");
            var out = new StringBuilder("🌤 Thời tiết ").append(p.name()).append(": ")
                    .append(sky(((Number) first(daily, "weather_code")).intValue()))
                    .append("\nBây giờ ").append(degrees(current.get("temperature_2m")))
                    .append(" · cả ngày ").append(degrees(first(daily, "temperature_2m_min")))
                    .append(" đến ").append(degrees(first(daily, "temperature_2m_max")));
            if (first(daily, "precipitation_probability_max") instanceof Number rain) {
                out.append("\nKhả năng mưa ").append(rain.intValue()).append('%');
                if (rain.intValue() >= 50) out.append(" · nhớ mang áo mưa");
            }
            String result = out.toString();
            if (weather.size() > 500) weather.clear();
            weather.put(key, new Cached<>(result, time.now().plus(CACHE)));
            return result;
        } catch (RuntimeException e) {
            log.warn("Không lấy được thời tiết: {}", e.getClass().getSimpleName());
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

    private String newsSection(int count) {
        var headlines = headlines();
        if (headlines.isEmpty()) return "";
        var out = new StringBuilder("📰 Tin mới (Dân trí)");
        headlines.stream().limit(count).forEach(h -> out.append("\n• ").append(h.title()).append('\n').append(h.link()));
        return out.toString();
    }

    private List<Headline> headlines() {
        var hit = news;
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            byte[] xml = http.get().uri(newsUrl).exchange((req, res) -> {
                if (!res.getStatusCode().is2xxSuccessful()) return null;
                byte[] data = res.getBody().readNBytes(MAX_FEED + 1);
                return data.length > MAX_FEED ? null : data;
            });
            if (xml == null) return List.of();
            var list = parse(xml);
            if (!list.isEmpty()) news = new Cached<>(list, time.now().plus(CACHE));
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
