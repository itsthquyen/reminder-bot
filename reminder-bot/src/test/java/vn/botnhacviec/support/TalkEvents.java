package vn.botnhacviec.support;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.journal.constants.JournalConstants;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

/** Dựng lại các sự kiện không phải tin nhắn trong bộ hội thoại: tới giờ nhắc, hết giờ, bot hỏi trước. */
public class TalkEvents {

    /** 00:00 ngày 16/12/2026 giờ Việt Nam. */
    private static final Instant MIDNIGHT = Instant.parse("2026-12-15T17:00:00Z");

    /** Một khoản chi thật của từng nhóm, để câu “khoản nào vậy” có cái mà trả lời. */
    private static final Map<String, String> SAMPLES = Map.ofEntries(Map.entry("Ăn uống", "ăn lẩu"), Map.entry("Đi lại", "đổ xăng"), Map.entry("Mua sắm", "mua áo khoác"),
            Map.entry("Giải trí", "xem phim"), Map.entry("Chăm sóc cá nhân", "làm tóc"), Map.entry("Gia đình", "mua bỉm"), Map.entry("Quà tặng và hiếu hỉ", "mua quà sinh nhật"),
            Map.entry("Sức khỏe", "khám răng"), Map.entry("Sinh hoạt", "mua nồi cơm điện"), Map.entry("Cà phê", "uống cà phê"), Map.entry("Quần áo", "mua áo khoác"));

    private final MutableClock clock;
    private final ObjectProvider<ConversationService> bot;
    private final ReminderDispatchJob reminders;
    private final FeatureTickJob features;
    private final FeatureContextService contexts;
    private final JdbcTemplate db;
    private final FakeChannelAdapter telegram;

    public TalkEvents(MutableClock clock, ReminderDispatchJob reminders, FeatureTickJob features, FeatureContextService contexts, JdbcTemplate db, FakeChannelAdapter telegram,
                      ObjectProvider<ConversationService> bot) {
        this.clock = clock;
        this.reminders = reminders;
        this.features = features;
        this.contexts = contexts;
        this.db = db;
        this.telegram = telegram;
        this.bot = bot;
    }

    /** “[gửi file saoke.xlsx] nhập giúp mình”: gửi một tệp sao kê mẫu kèm chú thích. */
    public void sendFile(String chat, String turn) {
        String name = turn.substring("[gửi file ".length(), turn.indexOf(']'));
        String caption = turn.substring(turn.indexOf(']') + 1).strip();
        boolean picture = name.endsWith(".jpg");
        String ref = picture ? "anh-" + name : "file:" + Base64.getUrlEncoder().encodeToString(name.getBytes(StandardCharsets.UTF_8)) + ":" + name;
        telegram.photoStore.put(picture ? ref : name, name.endsWith(".xlsx") ? SampleStatement.workbook() : name.getBytes(StandardCharsets.UTF_8));
        bot.getObject().handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", caption).withPhoto(ref).withSourceId(UUID.randomUUID().toString()));
    }

    /** false nếu chưa dựng được sự kiện này, đoạn đó sẽ được bỏ qua. */
    public boolean happen(String chat, String event) {
        if (event.startsWith("báo ")) return warned(chat, event);
        if (event.startsWith("bot báo") && event.contains("mưa")) {
            contexts.open(account(chat), FeatureKind.RAIN_ALERT, WeatherAlertConstants.WARNED_STEP, "");
            return true;
        }
        if (event.equals("hết giờ")) {
            var ends = db.queryForList("select ends_at from focus_session where ends_at is not null and user_id=(select user_id from channel_account where external_user_id=?)", Long.class, chat);
            if (ends.isEmpty()) return false;
            clock.set(Instant.ofEpochSecond(ends.getFirst() + 5));
            features.tick();
            return true;
        }
        if (event.startsWith("bot hỏi:")) {
            contexts.open(account(chat), FeatureKind.JOURNAL, JournalConstants.ASKED_STEP, LocalDate.ofInstant(clock.instant(), ZoneId.of("Asia/Ho_Chi_Minh")).toString());
            return true;
        }
        if (event.startsWith("hỏi:")) {
            tell(chat, "thêm từ:" + event.substring(event.indexOf(':') + 1));
            tell(chat, "ôn bài");
            return true;
        }
        if (event.equals("hôm sau")) {
            clock.advance(Duration.ofDays(1));
            return true;
        }
        if (event.startsWith("tới giờ")) return nextReminder(chat);
        if (!event.matches("\\d\\d:\\d\\d")) return false;
        String[] hm = event.split(":");
        Instant at = MIDNIGHT.plus(Duration.ofMinutes(Integer.parseInt(hm[0]) * 60L + Integer.parseInt(hm[1]))).plusSeconds(10);
        // Giờ đã qua trong ngày thì lịch rơi vào ngày mai
        clock.set(at.isBefore(clock.instant()) ? at.plus(Duration.ofDays(1)) : at);
        reminders.tick();
        features.tick();
        return true;
    }

    /** Tới giờ của lời nhắc gần nhất. */
    private boolean nextReminder(String chat) {
        var at = db.queryForObject("select min(fire_at) from reminder where status='PENDING' and user_id=(select user_id from channel_account where external_user_id=?)", java.sql.Timestamp.class, chat);
        if (at == null) return false;
        clock.set(at.toInstant().plusSeconds(10));
        reminders.tick();
        features.tick();
        return true;
    }

    /** Bot vừa chủ động báo một nhóm chi cao. Báo hạn mức thì đi kèm khoản vừa ghi nên không cần dựng gì. */
    private boolean warned(String chat, String event) {
        if (event.contains("hạn mức") || event.contains("%")) {
            // Ghi một khoản đủ lớn để bot tự báo thật
            db.query("select category,amount from finance_budget where user_id=(select user_id from channel_account where external_user_id=?) order by id desc limit 1", rs -> {
                long percent = event.contains("vượt") ? 110 : 85;
                spend(chat, rs.getString(1), rs.getLong(2) * percent / 100_000);
            }, chat);
            return true;
        }
        var category = ExpenseCategory.find(ChatLanguage.fold(event));
        if (category == null) return false;
        spend(chat, category.group(), 3000);
        contexts.open(account(chat), FeatureKind.UNUSUAL_SPENDING, InsightConstants.ALERTED_STEP, category.group());
        return true;
    }

    private void spend(String chat, String category, long thousands) {
        tell(chat, "chi " + SAMPLES.getOrDefault(category, "mua đồ") + " " + thousands + "k");
    }

    private void tell(String chat, String text) {
        bot.getObject().handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
    }

    private long account(String chat) {
        return db.queryForObject("select id from channel_account where external_user_id=?", Long.class, chat);
    }
}
