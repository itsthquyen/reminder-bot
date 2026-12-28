package vn.botnhacviec.daily.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.daily.constants.DailyCodes;
import vn.botnhacviec.daily.constants.DailyInfoMessages;
import vn.botnhacviec.daily.constants.DailyInfoPatterns;
import vn.botnhacviec.daily.constants.DailyLimits;
import vn.botnhacviec.daily.constants.DailyWords;
import vn.botnhacviec.daily.dto.NewsHeadline;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.repository.DailyInfoRepository;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.daily.utils.NewsFeedParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.regex.Matcher;
import java.net.http.HttpClient;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DailyInfoServiceImpl implements DailyInfoService {
    private static final Logger log = LoggerFactory.getLogger(DailyInfoServiceImpl.class);
    private static final Duration CACHE = Duration.ofMinutes(20);
    private static final int MAX_FEED = 2_000_000;
    private static final int MORNING_HEADLINES = 5;
    private static final String HOME_FEED = "/home.rss";
    private static final String HOT_FEED = "/su-kien.rss";
    /** Chủ đề → tên tệp RSS và tên hiện cho người dùng. */
    private static final Map<String, String[]> FEEDS =
            Map.ofEntries(feed("the thao", "the-thao", DailyInfoMessages.THE_THAO), feed("bong da", "the-thao", DailyInfoMessages.THE_THAO),
            feed("kinh te", "kinh-doanh", "kinh doanh"), feed("kinh doanh", "kinh-doanh", "kinh doanh"),
                    feed("tai chinh", "kinh-doanh", "kinh doanh"), feed("chung khoan", "kinh-doanh", "kinh doanh"),
            feed("the gioi", "the-gioi", DailyInfoMessages.THE_GIOI), feed("quoc te", "the-gioi", DailyInfoMessages.THE_GIOI),
                    feed("phap luat", "phap-luat", DailyInfoMessages.PHAP_LUAT), feed("giai tri", "giai-tri", DailyInfoMessages.GIAI_TRI),
                    feed("showbiz", "giai-tri", DailyInfoMessages.GIAI_TRI),
            feed("cong nghe", "cong-nghe", DailyInfoMessages.CONG_NGHE), feed("suc khoe", "suc-khoe", DailyInfoMessages.SUC_KHOE),
                    feed("giao duc", "giao-duc", DailyInfoMessages.GIAO_DUC),
            feed("thoi su", "thoi-su", DailyInfoMessages.THOI_SU), feed("chinh tri", "thoi-su", DailyInfoMessages.THOI_SU),
                    feed("trong nuoc", "thoi-su", DailyInfoMessages.THOI_SU));

    private static Map.Entry<String, String[]> feed(String word, String file, String name) { return Map.entry(word, new String[]{file, name}); }

    private static final UserPlace DEFAULT = new UserPlace(DailyInfoMessages.HA_NOI, 21.0285, 105.8542);
    private record Cached<T>(T value, Instant until) {}

    private final RestClient http;
    private final DailyInfoRepository repository;
    private final TimeProvider time;
    private final boolean enabled;
    private final String weatherUrl;
    private final String geocodeUrl;
    private final String newsUrl;
    private final Map<String, Cached<Map<String, Object>>> weather = new ConcurrentHashMap<>();
    private final Map<String, Cached<List<NewsHeadline>>> news = new ConcurrentHashMap<>();

    @Autowired
    public DailyInfoServiceImpl(RestClient.Builder builder, DailyInfoRepository repository, TimeProvider time,
              @Value("${app.daily.enabled:true}") boolean enabled,
              @Value("${app.daily.weather-url:https://api.open-meteo.com/v1/forecast}") String weatherUrl,
              @Value("${app.daily.geocode-url:https://geocoding-api.open-meteo.com/v1/search}") String geocodeUrl,
              @Value("${app.daily.news-url:https://dantri.com.vn/rss/home.rss}") String newsUrl) {
        this(withTimeouts(builder).build(), repository, time, enabled, weatherUrl, geocodeUrl, newsUrl);
    }

    public DailyInfoServiceImpl(RestClient http, DailyInfoRepository repository, TimeProvider time, boolean enabled,
              String weatherUrl, String geocodeUrl, String newsUrl) {
        this.http = http;
        this.repository = repository;
        this.time = time;
        this.enabled = enabled;
        this.weatherUrl = weatherUrl;
        this.geocodeUrl = geocodeUrl;
        this.newsUrl = newsUrl;
    }

    private static RestClient.Builder withTimeouts(RestClient.Builder builder) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(DailyLimits.CONNECT_SECONDS))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(DailyLimits.READ_SECONDS));
        return builder.clone().requestFactory(factory);
    }

    @Override
    public Optional<String> reply(long userId, ZoneId zone, String text) {
        return Decision.firstOf(new DailyQuestion(userId, zone, text), null,
                this::readQuestion, this::commands, this::findPlace, this::forecast);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DailyQuestion {
        private final long userId;
        private final ZoneId zone;
        private String text;
        private String clean;
        private String f;
        private Matcher command;
        private Matcher set;
        private boolean news;
        private boolean asks;
        private String where;
        private UserPlace place;

        private DailyQuestion(long userId, ZoneId zone, String text) {
            this.userId = userId;
            this.zone = zone;
            this.text = text;
        }
    }

    /** Hỏi thời tiết, tin tức hay đặt nơi mặc định. */
    private Decision<Optional<String>> readQuestion(DailyQuestion turn) {
        turn.text = TextNormalizer.nfc(turn.text);
        turn.clean = DailyInfoPatterns.REPLY_PATTERN.matcher(turn.text.strip()).replaceFirst("").strip();
        turn.f = ChatLanguage.fold(turn.clean);
        if (turn.f.length() > DailyLimits.MAX_QUESTION) return Decision.of(Optional.empty());
        turn.command = DailyInfoPatterns.COMMAND.matcher(turn.f);
        turn.set = DailyInfoPatterns.SET.matcher(turn.f);
        // "bất kỳ", "tất cả" bỏ dấu trùng "bật", "tắt"
        turn.news = DailyInfoPatterns.NEWS.matcher(ChatLanguage.fold(DailyInfoPatterns.BAT_KY_CU_TAT.matcher(turn.clean).replaceAll(" ")
                .replaceAll("\\s+", " "))).matches();
        turn.asks = (DailyInfoPatterns.WEATHER.matcher(turn.clean).find() || DailyInfoPatterns.GEAR.matcher(turn.text.strip()).find())
                && !DailyInfoPatterns.NOT_WEATHER.matcher(turn.clean).find();
        return Decision.next();
    }

    /** Các lệnh và phần tin tức. */
    private Decision<Optional<String>> commands(DailyQuestion turn) {
        if (turn.command.matches()) {
            if (!enabled) return Decision.of(Optional.of(DailyInfoMessages.PHAN_THOI_TIET_VA_TIN));
            if (turn.command.group(1).equals(DailyWords.TINTUC)) turn.news = true;
            else if (turn.command.group(2) != null) return Decision.of(Optional.of(choose(turn.userId, turn.zone, turn.command.group(2))));
            else return Decision.of(Optional.of(today(turn.userId, turn.zone)));
        }
        if (!turn.news && !turn.set.matches() && !turn.asks) return Decision.of(Optional.empty());
        if (!enabled) return Decision.of(Optional.of(DailyInfoMessages.PHAN_THOI_TIET_VA_TIN));
        if (turn.set.matches()) return Decision.of(Optional.of(choose(turn.userId, turn.zone, turn.set.group(1) != null ? turn.set.group(1)
                : turn.set.group(2))));
        if (turn.news) {
            var topic = DailyInfoPatterns.TOPIC.matcher(turn.f);
            String[] feed = topic.find() ? FEEDS.get(topic.group(1)) : null;
            // Chỉ nguồn mặc định có tệp riêng cho từng chủ đề
            boolean byTopic = feed != null && newsUrl.endsWith("/home.rss");
            String section = byTopic ? newsSection(DailyLimits.HEADLINES, DailyInfoPatterns.HOME_RSS.matcher(newsUrl)
                    .replaceFirst(feed[0] + ".rss"), DailyInfoMessages.TIN.formatted(feed[1])) : newsSection(DailyLimits.HEADLINES);
            return Decision.of(Optional.of(section.isEmpty() ? DailyInfoMessages.CHUA_LAY_DUOC_TIN_LUC
                    : section + (feed != null && !byTopic ? DailyInfoMessages.MINH_CHUA_LOC_DUOC_TIN : "")));
        }
        // Phần còn lại sau khi bỏ các từ hỏi thời tiết là tên nơi, ví dụ "cuối tuần đi Đà Lạt thời tiết sao"
        return Decision.next();
    }

    /** Tên nơi là phần còn lại sau khi bỏ các từ hỏi thời tiết. */
    private Decision<Optional<String>> findPlace(DailyQuestion turn) {
        turn.where = DailyInfoPatterns.REPLY_PATTERN_2.matcher(DailyInfoPatterns.WORDS.matcher(turn.clean).replaceAll(" ")).replaceAll(" ")
                .replaceAll("\\s+", " ").strip();
        var tricky = DailyInfoPatterns.TRICKY_PLACE.matcher(turn.clean);
        if (tricky.find()) turn.where = tricky.group(1);
        turn.place = place(turn.userId);
        if (turn.where.length() >= 2) {
            boolean named = tricky.reset().find() || turn.where.chars().anyMatch(Character::isUpperCase)
                    || DailyInfoPatterns.TAI_DI_THOI_TIET.matcher(turn.f).matches();
            if (!named || turn.where.length() > DailyLimits.MAX_PLACE_ASKED) return Decision.of(Optional.empty());
            UserPlace found = find(turn.where);
            if (found == null) return Decision.of(Optional.of(DailyInfoMessages.MINH_KHONG_TIM_THAY_NOI.formatted(turn.where)));
            turn.place = found;
        }
        return Decision.next();
    }

    /** Hỏi ngày nào thì trả lời dự báo ngày đó. */
    private Decision<Optional<String>> forecast(DailyQuestion turn) {
        LocalDate today = time.nowIn(turn.zone).toLocalDate();
        LocalDate from = today;
        LocalDate to = today;
        if (DailyInfoPatterns.NGAY_KIA_MOT.matcher(turn.f).matches() || DailyInfoPatterns.MOT.matcher(turn.clean).matches()) from = to = today.plusDays(2);
        else if (DailyInfoPatterns.MAI.matcher(turn.f).matches()) from = to = today.plusDays(1);
        else if (dated(turn.f, today) != null) from = to = dated(turn.f, today);
        else if (turn.f.contains(DailyWords.CUOI_TUAN)) {
            from = today.getDayOfWeek() == DayOfWeek.SUNDAY ? today : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            to = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        } else {
            var wd = DailyInfoPatterns.THU_HAI_BA_TU.matcher(turn.f);
            if (wd.find()) {
                int d = wd.group(2) != null ? 7 : wd.group(1).matches("\\d") ? Integer.parseInt(wd.group(1)) - 1
                        : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(1)) + 1;
                from = to = DailyInfoPatterns.TUAN_SAU_TOI.matcher(turn.f).matches() ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(d - 1)
                        : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
            } else if (DailyInfoPatterns.TUAN_MAY_NGAY_TOI.matcher(turn.f).matches()) to = today.plusDays(DailyLimits.FORECAST_DAYS_AHEAD);
        }
        if (from.isBefore(today)
                || from.isAfter(today.plusDays(DailyLimits.FORECAST_DAYS_AHEAD)))
                    return Decision.of(Optional.of(DailyInfoMessages.MINH_CHI_XEM_DUOC_DU.formatted(
                            today.plusDays(DailyLimits.FORECAST_DAYS_AHEAD).format(DateTimeFormatter.ofPattern("dd/MM")))));
        if (from.equals(today) && to.equals(today)) return Decision.of(Optional.of(turn.where.length() < 2 ? today(turn.userId, turn.zone)
                : orSorry(now(turn.place, turn.zone))));
        return Decision.of(Optional.of(orSorry(days(turn.place, turn.zone, today, from, to))));
    }

    private static LocalDate dated(String f, LocalDate today) {
        var m = DailyInfoPatterns.NGAY_THANG.matcher(f);
        if (!m.find()) return null;
        try {
            var day = LocalDate.of(today.getYear(), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            return day.isBefore(today) ? day.plusYears(1) : day;
        } catch (DateTimeException e) { return null; }
    }

    private static String orSorry(String section) {
        return section.isEmpty() ? DailyInfoMessages.CHUA_LAY_DUOC_THOI_TIET : section;
    }

    private String today(long userId, ZoneId zone) {
        String section = weatherSection(userId, zone);
        return section.isEmpty() ? orSorry(section) : DailyInfoMessages.DOI_NOI_XEM_THOITIET_DA.formatted(section);
    }

    @Override
    public String morning(long userId, ZoneId zone) {
        if (!enabled) return "";
        var parts = new ArrayList<String>();
        String w = weatherSection(userId, zone);
        if (!w.isEmpty()) parts.add(w);
        String n = hotNews();
        if (!n.isEmpty()) parts.add(n);
        return String.join("\n\n", parts);
    }

    /** Mục Sự kiện của Dân trí gom tin nóng; không lấy được thì dùng tin mới chung. */
    private String hotNews() {
        String hot = newsUrl.endsWith(HOME_FEED) ? newsSection(MORNING_HEADLINES, newsUrl.replace(HOME_FEED, HOT_FEED), DailyInfoMessages.TIN_NONG) : "";
        return hot.isEmpty() ? newsSection(MORNING_HEADLINES) : hot;
    }

    private UserPlace place(long userId) {
        var rows = repository.findAppUserByIdAndPlaceName(userId);
        return rows.isEmpty() ? DEFAULT : rows.getFirst();
    }

    private UserPlace find(String typed) {
        String name = ChatLanguage.fold(typed);
        String search = DailyInfoPatterns.TP_HCM_HO_CHI.matcher(name).matches() ? DailyInfoMessages.HO_CHI_MINH : typed.strip();
        try {
            Map<String, Object> body = http.get().uri(geocodeUrl + "?name={n}&count=5&language=vi", search)
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            var results = body == null ? null : (List<?>) body.get("results");
            if (results == null || results.isEmpty()) return null;
            Map<?, ?> found = (Map<?, ?>) results.stream().filter(r -> DailyCodes.VN.equals(((Map<?, ?>) r).get("country_code")))
                    .map(r -> (Object) r).findFirst().orElse(results.getFirst());
            return new UserPlace(String.valueOf(found.get("name")), ((Number) found.get("latitude")).doubleValue(),
                    ((Number) found.get("longitude")).doubleValue());
        } catch (RuntimeException e) {
            log.warn("Không tìm được nơi xem thời tiết: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private String choose(long userId, ZoneId zone, String typed) {
        if (typed.strip().length() > DailyLimits.MAX_PLACE_NAME) return DailyInfoMessages.TEN_NOI_DAI_QUA_VI;
        UserPlace p = find(typed);
        if (p == null) return DailyInfoMessages.MINH_KHONG_TIM_THAY_NOI_2;
        repository.updateAppUserPlaceNamePlaceLatById(p.name(), p.lat(), p.lon(), userId);
        String section = weatherSection(userId, zone);
        return DailyInfoMessages.DA_CHON_DE_XEM_THOI.formatted(p.name(), (section.isEmpty() ? "" : "\n" + section));
    }

    private String weatherSection(long userId, ZoneId zone) { return now(place(userId), zone); }

    /** Dự báo 7 ngày của một nơi, giữ lại 20 phút. Null nếu nguồn lỗi. */
    private Map<String, Object> forecast(UserPlace p, ZoneId zone) {
        String key = p.lat() + "," + p.lon() + "," + zone;
        var hit = weather.get(key);
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            Map<String, Object> body = http.get().uri(weatherUrl + "?latitude={a}&longitude={o}&current=temperature_2m"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                            + "&timezone={z}&forecast_days=7", p.lat(), p.lon(), zone.getId())
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (body == null || !(body.get("daily") instanceof Map<?, ?>)) return null;
            if (weather.size() > DailyLimits.MAX_CACHED_PLACES) weather.clear();
            weather.put(key, new Cached<>(body, time.now().plus(CACHE)));
            return body;
        } catch (RuntimeException e) {
            log.warn("Không lấy được thời tiết: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private String now(UserPlace p, ZoneId zone) {
        var body = forecast(p, zone);
        if (body == null) return "";
        try {
            var daily = (Map<?, ?>) body.get("daily");
            var out = new StringBuilder(DailyInfoMessages.THOI_TIET).append(p.name()).append(": ")
                    .append(sky(((Number) first(daily, "weather_code")).intValue()))
                    .append(DailyInfoMessages.BAY_GIO).append(degrees(((Map<?, ?>) body.get("current")).get("temperature_2m")))
                    .append(DailyInfoMessages.CA_NGAY).append(degrees(first(daily, "temperature_2m_min")))
                    .append(DailyInfoMessages.DEN).append(degrees(first(daily, "temperature_2m_max")));
            if (first(daily, "precipitation_probability_max") instanceof Number rain) {
                out.append(DailyInfoMessages.KHA_NANG_MUA).append(rain.intValue()).append('%');
                if (rain.intValue() >= DailyLimits.UMBRELLA_PERCENT) out.append(DailyInfoMessages.NHO_MANG_AO_MUA);
            }
            return out.toString();
        } catch (RuntimeException e) {
            log.warn("Dữ liệu thời tiết không đúng dạng: {}", e.getClass().getSimpleName());
            return "";
        }
    }

    private String days(UserPlace p, ZoneId zone, LocalDate today, LocalDate from, LocalDate to) {
        var body = forecast(p, zone);
        if (body == null) return "";
        try {
            var daily = (Map<?, ?>) body.get("daily");
            var codes = (List<?>) daily.get("weather_code");
            var out = new StringBuilder(DailyInfoMessages.THOI_TIET).append(p.name());
            int shown = 0;
            for (var d = from; !d.isAfter(to); d = d.plusDays(1)) {
                int i = (int) ChronoUnit.DAYS.between(today, d);
                if (i < 0 || i >= codes.size()) continue;
                Object rain = ((List<?>) daily.get("precipitation_probability_max")).get(i);
                out.append("\n").append(VnFormat.dayName(d.getDayOfWeek())).append(d.format(DateTimeFormatter.ofPattern(" dd/MM")))
                        .append(": ").append(sky(((Number) codes.get(i)).intValue()))
                        .append(", ").append(degrees(((List<?>) daily.get("temperature_2m_min")).get(i))).append(DailyInfoMessages.DEN)
                                .append(degrees(((List<?>) daily.get("temperature_2m_max")).get(i)));
                if (rain instanceof Number n) out.append(DailyInfoMessages.KHA_NANG_MUA_2).append(n.intValue()).append('%');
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
    public static String sky(int code) {
        if (code == 0) return DailyInfoMessages.TROI_QUANG;
        if (code <= 2) return DailyInfoMessages.IT_MAY;
        if (code == 3) return DailyInfoMessages.NHIEU_MAY;
        if (code == 45 || code == 48) return DailyInfoMessages.SUONG_MU;
        if (code >= 51 && code <= 57) return DailyInfoMessages.MUA_PHUN;
        if (code >= 61 && code <= 67) return DailyInfoMessages.CO_MUA;
        if (code >= 71 && code <= 77) return DailyInfoMessages.CO_TUYET;
        if (code >= 80 && code <= 82) return DailyInfoMessages.MUA_RAO;
        if (code >= 95) return DailyInfoMessages.CO_DONG;
        return DailyInfoMessages.THOI_TIET_THAY_DOI;
    }

    private String newsSection(int count) { return newsSection(count, newsUrl, DailyInfoMessages.TIN_MOI); }

    private String newsSection(int count, String url, String title) {
        var headlines = headlines(url);
        if (headlines.isEmpty()) return "";
        var out = new StringBuilder(DailyInfoMessages.NEWS_SECTION_TEXT).append(title).append(DailyInfoMessages.DAN_TRI);
        headlines.stream().limit(count).forEach(h -> out.append("\n• ").append(h.title()).append('\n').append(h.link()));
        return out.toString();
    }

    private List<NewsHeadline> headlines(String url) {
        var hit = news.get(url);
        if (hit != null && time.now().isBefore(hit.until())) return hit.value();
        try {
            byte[] xml = http.get().uri(url).exchange((req, res) -> {
                if (!res.getStatusCode().is2xxSuccessful()) return null;
                byte[] data = res.getBody().readNBytes(MAX_FEED + 1);
                return data.length > MAX_FEED ? null : data;
            });
            if (xml == null) return List.of();
            var list = NewsFeedParser.parse(xml);
            if (!list.isEmpty()) news.put(url, new Cached<>(list, time.now().plus(CACHE)));
            return list;
        } catch (Exception e) {
            log.warn("Không lấy được tin: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }
}
