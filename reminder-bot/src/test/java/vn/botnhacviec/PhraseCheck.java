package vn.botnhacviec;

import com.sun.net.httpserver.HttpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Chạy một đoạn hội thoại rồi so dữ liệu thật trong cơ sở dữ liệu với đáp án: đúng, chưa hiểu hay ghi sai. */
abstract class PhraseCheck extends FlowTestBase {
    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    static final Pattern GENERIC = Pattern.compile("chua thay thoi gian trong cau nay|minh khong thay ban luu thong tin nay"
            + "|^minh chua dat lich\\. muon duoc nhac");

    @Autowired JdbcTemplate db;
    @Autowired CryptoService crypto;
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired ReminderDispatchJob scheduler;

    @DynamicPropertySource
    static void fakeWeatherAndNews(DynamicPropertyRegistry registry) throws Exception {
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = String.valueOf(exchange.getRequestURI().getQuery()).toLowerCase(Locale.ROOT);
            String body = switch (path) {
                case "/news" -> "<rss><channel><item><title>Tin thử</title><link>https://example.com/1</link></item></channel></rss>";
                case "/geo" -> {
                    query = ChatLanguage.fold(query);
                    String name = query.contains("lat") ? "Đà Lạt" : query.contains("ho chi minh") ? "Thành phố Hồ Chí Minh"
                            : query.contains("noi") ? "Hà Nội" : "Nơi khác";
                    yield "{\"results\":[{\"name\":\"" + name + "\",\"latitude\":11.9,\"longitude\":108.4,\"country_code\":\"VN\"}]}";
                }
                // Hôm nay nhiều mây 0%, ngày mai mưa 80%, các ngày sau 10%
                default -> "{\"current\":{\"temperature_2m\":16.0},\"daily\":{"
                        + "\"time\":[\"2026-12-16\",\"2026-12-17\",\"2026-12-18\",\"2026-12-19\",\"2026-12-20\",\"2026-12-21\",\"2026-12-22\"],"
                        + "\"weather_code\":[3,61,0,1,2,3,3],\"temperature_2m_min\":[11,12,13,14,15,16,17],"
                        + "\"temperature_2m_max\":[19,18,20,21,22,23,24],\"precipitation_probability_max\":[0,80,10,10,10,10,10]}}";
            };
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", path.equals("/news") ? "application/xml" : "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        registry.add("app.daily.enabled", () -> "true");
        registry.add("app.daily.weather-url", () -> base + "/weather");
        registry.add("app.daily.geocode-url", () -> base + "/geo");
        registry.add("app.daily.news-url", () -> base + "/news");
    }

    record Phrase(boolean measured, String group, String talk, String state, String reply) {}
    void beforeLast(Phrase phrase, String chat) {
    }

    /** Phần của tin bot gửi được đem ra so. */
    String heard(vn.botnhacviec.channel.OutgoingMessage message) {
        return message.text();
    }

    enum Result { RIGHT, MISSED, WRONG }

    Result check(Phrase phrase, String[] actual) {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        String chat = UUID.randomUUID().toString();
        String[] turns = phrase.talk().split(" >> ");
        List<String> before = List.of();
        int sent = 0;
        for (int i = 0; i < turns.length; i++) {
            if (i == turns.length - 1) {
                before = state(chat);
                beforeLast(phrase, chat);
                sent = tg.sent.size();
            }
            if (turns[i].strip().matches("~\\d{1,2}:\\d{2}")) {
                // Tới giờ đó và bot tự gửi lời nhắc
                clock.set(java.time.LocalDate.of(2026, 12, 16).atTime(java.time.LocalTime.parse(turns[i].strip().substring(1), DateTimeFormatter.ofPattern("H:mm"))).atZone(ZONE).toInstant().plusSeconds(10));
                scheduler.tick();
                continue;
            }
            if (turns[i].strip().matches("\\+\\d+")) {
                // Bao nhiêu phút trôi qua mà không ai nói gì
                clock.advance(java.time.Duration.ofMinutes(Long.parseLong(turns[i].strip().substring(1))));
                continue;
            }
            bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "T", turns[i].strip())
                    .withSourceId(chat + "/" + i));
        }
        var after = state(chat);
        String raw = String.join("\n", tg.sent.subList(sent, tg.sent.size()).stream().filter(m -> m.chatId().equals(chat) && !m.message().text().startsWith("Chào T!")).map(m -> heard(m.message())).toList());
        String reply = ChatLanguage.fold(raw).replaceAll("\\s+", " ");
        actual[0] = String.join("; ", after);
        actual[1] = raw.replaceAll("\\s+", " ");
        String wanted = phrase.reply();
        boolean preview = wanted.startsWith("?");
        String regex = preview ? wanted.substring(1) : wanted;
        boolean answers = !regex.isEmpty() && !GENERIC.matcher(reply).find() && Pattern.compile(regex).matcher(reply).find();
        boolean unchanged = after.equals(before);
        boolean expected = false;
        for (String option : phrase.state().split(" // "))
            expected |= option.strip().equals("*") || option.strip().equals("=") ? option.strip().equals("*") || unchanged : matches(option.strip(), after);
        if (expected && (preview || regex.isEmpty() || answers)) return Result.RIGHT;
        if (preview && unchanged && answers) return Result.RIGHT;
        return unchanged ? Result.MISSED : Result.WRONG;
    }

    // ------------------------------------------------------------------ dữ liệu thật trong DB

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MM-dd");

    private static String day(LocalDate d) {
        return d.getYear() == 2026 ? d.format(SHORT) : d.toString();
    }

    private String open(String encrypted) {
        return ChatLanguage.fold(crypto.decryptText(encrypted)).replace(';', ',');
    }

    private List<String> state(String chat) {
        var users = db.queryForList("select user_id from channel_account where external_user_id=?", Long.class, chat);
        if (users.isEmpty()) return List.of();
        long uid = users.getFirst();
        var out = new ArrayList<String>();
        db.query("select event_at,content,recurrence,remind_before_minutes from reminder where user_id=? and status='PENDING'", rs -> {
            LocalDateTime at = rs.getTimestamp(1).toInstant().atZone(ZONE).toLocalDateTime();
            int early = rs.getInt(4);
            out.add("R " + day(at.toLocalDate()) + " " + at.toLocalTime() + " ^" + early + " /"
                    + (rs.getString(3) == null ? "" : rs.getString(3).replace('|', ' ')) + " ~" + ChatLanguage.fold(rs.getString(2)).replace(';', ','));
        }, uid);
        db.query("select amount,is_income,spent_on,label_enc from spending_entry where user_id=?", rs -> {
            out.add("S " + (rs.getBoolean(2) ? "+" : "-") + rs.getLong(1) + " " + day(rs.getDate(3).toLocalDate()) + " ~" + open(rs.getString(4)));
        }, uid);
        db.query("select content_enc from note where user_id=?", rs -> { out.add("N ~" + open(rs.getString(1))); }, uid);
        db.query("select amount,receivable,creditor_enc from personal_debt where user_id=? and closed=false", rs -> {
            out.add("D " + (rs.getBoolean(2) ? "+" : "-") + rs.getLong(1) + " ~" + open(rs.getString(3)));
        }, uid);
        db.query("select w.name_enc,w.opening+coalesce((select sum(f.delta) from wallet_flow f where f.wallet_id=w.id),0) from finance_wallet w where w.user_id=? and w.archived=false",
                rs -> { out.add("W " + rs.getLong(2) + " ~" + open(rs.getString(1))); }, uid);
        db.query("select category,amount from finance_budget where user_id=?",
                rs -> { out.add("B " + rs.getLong(2) + " ~" + ChatLanguage.fold(rs.getString(1))); }, uid);
        db.query("select kind,title_enc,detail_enc from personal_item where user_id=?",
                rs -> { out.add("P " + rs.getString(1) + " ~" + open(rs.getString(2)) + " " + open(rs.getString(3))); }, uid);
        db.query("select title_enc from spending_trip where user_id=? and active=true", rs -> { out.add("T ~" + open(rs.getString(1))); }, uid);
        db.query("select quiet_from,quiet_to,briefing_morning,briefing_evening,digest_time,place_name from app_user where id=?", rs -> {
            if (rs.getTime(1) != null) out.add("Q " + rs.getTime(1).toLocalTime() + "-" + rs.getTime(2).toLocalTime());
            if (rs.getTime(3) != null) out.add("G " + rs.getTime(3).toLocalTime() + "-" + rs.getTime(4).toLocalTime());
            String digest = rs.getTime(5) == null ? "tat" : rs.getTime(5).toLocalTime().toString();
            if (!digest.equals("07:00")) out.add("M " + digest);
            if (rs.getString(6) != null) out.add("H " + ChatLanguage.fold(rs.getString(6)));
        }, uid);
        if (db.queryForObject("select count(*) from chat_lesson where user_id=?", Long.class, uid) > 0) out.add("L");
        Collections.sort(out);
        return out;
    }

    /** Mỗi mục mong đợi phải khớp đúng một mục thật, không thừa không thiếu. */
    private static boolean matches(String wanted, List<String> actual) {
        if (wanted.equals("-")) return actual.isEmpty();
        var left = new ArrayList<>(actual);
        for (String token : wanted.split(";")) {
            int hit = -1;
            for (int i = 0; i < left.size() && hit < 0; i++) if (matchesOne(token.strip(), left.get(i))) hit = i;
            if (hit < 0) return false;
            left.remove(hit);
        }
        return left.isEmpty();
    }

    private static final Pattern REMINDER = Pattern.compile("R (\\S+) (\\S+)(?: ~([^/^]+?))?(?: \\^(\\d+))?(?: /(.+))?");
    private static final Pattern ENTRY = Pattern.compile("S ([+-]\\d+)(?: (\\*|[\\d-]{5,10}))?(?: ~(.+))?");

    private static boolean matchesOne(String want, String have) {
        if (want.charAt(0) != have.charAt(0)) return false;
        String text = have.contains("~") ? have.substring(have.indexOf('~') + 1) : "";
        String head = have.contains("~") ? have.substring(0, have.indexOf('~')).strip() : have;
        String[] h = head.split(" ");
        switch (want.charAt(0)) {
            case 'R' -> {
                var m = REMINDER.matcher(want);
                if (!m.matches()) throw new IllegalArgumentException(want);
                String rule = head.substring(head.indexOf('/') + 1).strip();
                return (m.group(1).equals("*") || m.group(1).equals(h[1])) && (m.group(2).equals("*") || m.group(2).equals(h[2]))
                        && (m.group(3) == null || text.contains(m.group(3).strip()))
                        && h[3].equals("^" + (m.group(4) == null ? "0" : m.group(4)))
                        && (m.group(5) == null ? rule.isEmpty() : rule.startsWith(m.group(5)));
            }
            case 'S' -> {
                var m = ENTRY.matcher(want);
                if (!m.matches()) throw new IllegalArgumentException(want);
                String date = m.group(2) == null ? "12-16" : m.group(2);
                return m.group(1).equals(h[1]) && (date.equals("*") || date.equals(h[2])) && (m.group(3) == null || text.contains(m.group(3)));
            }
            case 'D' -> { String[] w = want.split(" ", 3); return w[1].equals(h[1]) && text.contains(w[2]); }
            case 'W', 'B' -> {
                int cut = want.lastIndexOf(' ');
                return want.substring(cut + 1).equals(h[1]) && text.contains(want.substring(2, cut));
            }
            case 'P' -> { String[] w = want.split(" ", 3); return w[1].equals(h[1]) && text.contains(w[2].substring(1)); }
            case 'N' -> { return text.contains(want.substring(3)); }
            case 'T' -> { return text.contains(want.substring(2)); }
            default -> { return want.equals(have); }
        }
    }
}
