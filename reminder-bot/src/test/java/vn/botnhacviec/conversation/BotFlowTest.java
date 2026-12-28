package vn.botnhacviec.conversation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.reminder.repository.DeliveryLogRepository;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiểm thử cả luồng: người dùng nhắn → tạo nhắc → tua đồng hồ → scheduler gửi → bấm nút.
 * Mặc định dùng H2 trong bộ nhớ + Flyway thật + adapter giả (không gọi Telegram thật).
 * Chạy với PostgreSQL thật: đặt biến môi trường TEST_DB_URL, TEST_DB_USER, TEST_DB_PASSWORD (xem README).
 */
class BotFlowTest extends FlowTestBase {

    /** Id người dùng ngẫu nhiên → chạy lại nhiều lần trên cùng database PostgreSQL vẫn không đụng nhau. */
    private static final AtomicLong IDS = new AtomicLong(ThreadLocalRandom.current().nextLong(1_000_000, 1_000_000_000));
    /** 10:00 sáng 15/12/2026 giờ Việt Nam (Thứ Ba). */
    private static final Instant START = Instant.parse("2026-12-15T03:00:00Z");

    @Autowired ConversationService conversation;
    @Autowired ReminderDispatchJob scheduler;
    @Autowired BriefingService digest;
    @Autowired ReminderRepository reminders;
    @Autowired ChannelAccountRepository accounts;
    @Autowired WorkspaceRepository workspaces;
    @Autowired DeliveryLogRepository logs;
    @Autowired FakeChannelAdapter fake;
    @Autowired MutableClock clock;

    private String chat;

    @BeforeEach
    void setUp() {
        clock.set(START);
        fake.clearFailures();
        chat = String.valueOf(IDS.incrementAndGet()); // mỗi test một người dùng riêng
    }

    private void say(String text) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Minh", text));
    }

    private void press(String data) {
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Minh", "cb", data, "1", "tin cũ"));
    }

    @Test
    void menuButtonsRunTheMatchingCommand() {
        say("/menu");
        var menu = fake.last(chat);
        assertThat(menu.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::data))
                .contains("menu:list", "menu:notes", "menu:month", "menu:help");
        press("menu:help");
        assertThat(fake.last(chat).text()).contains("Mình là bot nhắc việc");
        press("menu:notes");
        assertThat(fake.last(chat).text()).contains("ghi chú");
        for (var row : menu.buttons()) {
            for (var button : row) {
                press(button.data());
                assertThat(fake.last(chat).text()).doesNotContain("không biết lệnh", "không còn dùng được");
            }
        }
    }

    @Test
    void pinnedMenuKeySendsItsLabelAndRunsTheCommand() {
        say("📊 Thu chi tháng này");
        assertThat(fake.last(chat).text()).contains("📊").doesNotContain("Chưa ghi");
        say("📋 Việc sắp tới");
        assertThat(fake.last(chat).text()).doesNotContain("không biết lệnh");
    }

    private Reminder only() {
        Long uid = accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, chat).orElseThrow().getUserId();
        List<Reminder> all = reminders.findAll().stream().filter(r -> r.getUserId().equals(uid)).toList();
        assertThat(all).hasSize(1);
        return all.getFirst();
    }

    private Reminder reload(Reminder r) {
        return reminders.findById(r.getId()).orElseThrow();
    }

    private static String buttonData(OutgoingMessage m, String labelPrefix) {
        return m.buttons().stream().flatMap(List::stream)
                .filter(b -> b.label().startsWith(labelPrefix)).findFirst().orElseThrow().data();
    }

    @Test
    void startCreatesUserWorkspaceAndWelcomes() {
        say("/start");
        assertThat(fake.to(chat).getFirst().text()).contains("Chào Minh").contains("mai 8h nộp bài");
        assertThat(fake.last(chat).buttons()).hasSize(2);
        var acc = accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, chat).orElseThrow();
        assertThat(acc.isPrimary()).isTrue();
        assertThat(workspaces.findFirstByOwnerIdAndTypeOrderByIdAsc(acc.getUserId(), Workspace.Type.PERSONAL)).isPresent();
    }

    @Test
    void fullLifecycleCreateRemindSnoozeDone() {
        say("nhắc tôi mai 8h nộp bài");
        OutgoingMessage created = fake.last(chat);
        assertThat(created.text()).contains("Đã đặt nhắc: Nộp bài").contains("08:00 · Thứ Tư 16/12 (ngày mai)");
        Reminder r = only();
        assertThat(r.getEventAt()).isEqualTo(Instant.parse("2026-12-16T01:00:00Z")); // 08:00 VN = 01:00 UTC
        assertThat(r.getStatus()).isEqualTo(Reminder.Status.PENDING);

        say("/list");
        assertThat(fake.last(chat).text()).contains("1. 08:00 · Thứ Tư 16/12 (ngày mai) — Nộp bài");

        // Chưa tới giờ → không gửi
        clock.set(Instant.parse("2026-12-16T00:59:00Z"));
        scheduler.tick();
        assertThat(reload(r).getStatus()).isEqualTo(Reminder.Status.PENDING);

        // Tới giờ → gửi nhắc có nút
        clock.set(Instant.parse("2026-12-16T01:00:10Z"));
        scheduler.tick();
        OutgoingMessage due = fake.last(chat);
        assertThat(due.text()).startsWith("⏰ Đến giờ: Nộp bài");
        assertThat(reload(r).getStatus()).isEqualTo(Reminder.Status.SENT);
        assertThat(logs.findByReminderIdOrderByIdAsc(r.getId())).hasSize(1).allMatch(l -> l.isSuccess());

        // Bấm +10 phút
        press(buttonData(due, "⏰ +10"));
        Reminder snoozed = reload(r);
        assertThat(snoozed.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(snoozed.getFireAt()).isEqualTo(Instant.parse("2026-12-16T01:10:10Z"));
        assertThat(fake.acksTo(chat).getLast().append()).startsWith("⏰ Nhắc lại lúc 08:10");

        // Gửi lại sau 10 phút, bấm Xong
        clock.advance(Duration.ofMinutes(10));
        scheduler.tick();
        press(buttonData(fake.last(chat), "✔️"));
        assertThat(reload(r).getStatus()).isEqualTo(Reminder.Status.DONE);
        assertThat(fake.acksTo(chat).getLast().append()).isEqualTo("✔️ Đã xong");
    }

    @Test
    void cancelButtonOnConfirmation() {
        say("nhắc tôi thứ 6 14h thi");
        press(buttonData(fake.last(chat), "🗑"));
        assertThat(only().getStatus()).isEqualTo(Reminder.Status.PENDING);
        press(buttonData(fake.last(chat), "🗑️ Xác nhận"));
        assertThat(only().getStatus()).isEqualTo(Reminder.Status.CANCELLED);
    }

    @Test
    void otherUserCannotPressMyButtons() {
        say("nhắc tôi mai 8h nộp bài");
        String data = buttonData(fake.last(chat), "🗑");
        String other = String.valueOf(IDS.incrementAndGet());
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, other, other, "X", "cb", data, "1", "t"));
        assertThat(only().getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(fake.last(other).text()).contains("không còn");
    }

    @Test
    void timedDebtRequestKeepsAmountAndDoesNotPay() {
        say("tôi nợ Nam 2tr");
        say("ngày mai 9h nhắc mình trả nợ Nam 500k");
        assertThat(fake.last(chat).text()).contains("Đã đặt nhắc","09:00","Trả nợ Nam 500k");
        assertThat(only().getEventAt()).isEqualTo("2026-12-16T02:00:00Z");
        say("tôi nợ Nam bao nhiêu?");
        assertThat(fake.last(chat).text()).contains("2.000.000 đ");
    }

    @Test
    void workdaysAndAnniversariesAreStoredWithTheirRules() {
        say("nhắc tôi từ thứ hai đến thứ sáu 8h chấm công");
        assertThat(only().getRecurrence()).isEqualTo("WEEKLY|MO,TU,WE,TH,FR|08:00");
        say("nhắc tôi ngày 20/3 hàng năm lúc 8h sinh nhật mẹ, nhắc trước 1 ngày");
        assertThat(fake.last(chat).text()).contains("Sinh nhật mẹ","20/03","hằng năm","Nhắc trước 1 ngày");
        say("đừng nhắc tôi mỗi sáng 6h tập gym");
        assertThat(fake.last(chat).text()).doesNotContain("Đã đặt nhắc");
    }

    @Test
    void intervalReminderFiresTwiceAndSkipsMissedSlots() {
        say("cứ 30 phút nhắc tôi đứng dậy");
        assertThat(fake.last(chat).text()).contains("Đã đặt nhắc", "10:30", "mỗi 30 phút");
        Reminder r=only();
        clock.set(START.plusSeconds(1805));
        scheduler.tick();
        assertThat(reload(r).getEventAt()).isEqualTo(START.plusSeconds(3600));
        assertThat(fake.last(chat).text()).contains("Đứng dậy","11:00");
        clock.set(START.plusSeconds(3*3600+120));
        scheduler.tick();
        assertThat(reload(r).getEventAt()).isEqualTo(START.plusSeconds(3*3600+1800));
    }

    @Test
    void dailySlotsKeepTheEveningAfterTheMorningDelivery() {
        say("nhắc tôi mỗi ngày 11h và 20h đọc sách");
        assertThat(fake.last(chat).text()).contains("Đã đặt nhắc", "11:00, 20:00");
        Reminder r=only();
        clock.set(START.plusSeconds(3601));
        scheduler.tick();
        assertThat(reload(r).getEventAt()).isEqualTo(START.plusSeconds(36000));
        clock.set(START.plusSeconds(36001));
        scheduler.tick();
        assertThat(reload(r).getEventAt()).isEqualTo(START.plusSeconds(25*3600));
    }

    @Test
    void recurringPaymentsAreRemindersAndNotExpenses() {
        say("nhắc tôi cuối mỗi tháng 17h đóng tiền điện 500k");
        assertThat(fake.last(chat).text()).contains("Đã đặt nhắc","cuối tháng","500k");
        assertThat(only().getEventAt()).isEqualTo("2026-12-31T10:00:00Z");
        say("tổng chi tháng này");
        assertThat(fake.last(chat).text()).contains("Tổng chi 0 đ");
    }

    @Test
    void explicitRemindersDoNotCreateInvalidDatesOrGuessedTimes() {
        say("nhắc tôi 31/02 lúc 9h nộp bài");
        assertThat(fake.last(chat).text()).contains("Chưa đặt lịch");
        say("nhắc tôi mai 25h họp");
        assertThat(fake.last(chat).text()).contains("Chưa đặt lịch");
        say("đặt báo thức 6h15 sáng mai dậy đi làm");
        assertThat(fake.last(chat).text()).contains("Đã đặt nhắc", "Dậy đi làm","06:15");
        assertThat(only().isRecurring()).isFalse();
    }

    @Test
    void recurringReminderMovesToNextOccurrence() {
        say("nhắc tôi mỗi ngày 7h uống thuốc");
        Reminder r = only();
        assertThat(r.getEventAt()).isEqualTo(Instant.parse("2026-12-16T00:00:00Z"));
        clock.set(Instant.parse("2026-12-16T00:00:05Z"));
        scheduler.tick();
        assertThat(fake.last(chat).text()).contains("Uống thuốc").contains("Lần tới: 07:00 · Thứ Năm 17/12");
        Reminder after = reload(r);
        assertThat(after.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(after.getEventAt()).isEqualTo(Instant.parse("2026-12-17T00:00:00Z"));
    }

    @Test
    void remindBeforeFiresEarly() {
        say("thi 20/12 8h nhắc trước 1 ngày");
        Reminder r = only();
        assertThat(r.getFireAt()).isEqualTo(Instant.parse("2026-12-19T01:00:00Z"));
        assertThat(fake.last(chat).text()).contains("Nhắc trước 1 ngày");
    }

    @Test
    void quietHoursDeferDelivery() {
        say("/yenlang 23:00-06:00");
        assertThat(fake.last(chat).text()).contains("23:00").contains("06:00");
        clock.set(Instant.parse("2026-12-15T15:50:00Z")); // 22:50 VN
        say("nhắc tôi 30 phút nữa tắt đèn");
        clock.set(Instant.parse("2026-12-15T16:20:00Z")); // 23:20 VN → trong giờ yên lặng
        int before = fake.to(chat).size();
        scheduler.tick();
        Reminder r = only();
        assertThat(fake.to(chat)).hasSize(before);
        assertThat(r.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(r.getFireAt()).isEqualTo(Instant.parse("2026-12-15T23:00:00Z")); // 06:00 VN ngày 16
    }

    @Test
    void deleteAndEditByIndex() {
        say("nhắc tôi mai 8h nộp bài");
        say("nhắc tôi mai 9h họp nhóm");
        say("/sua 2 mai 10h30");
        assertThat(fake.last(chat).text()).contains("Đã sửa: Họp nhóm").contains("10:30");
        say("/xoa 1");
        assertThat(fake.last(chat).text()).contains("Nộp bài");
        press(buttonData(fake.last(chat), "🗑"));
        assertThat(fake.acksTo(chat).getLast().append()).contains("Đã hủy lịch nhắc");
        say("/xoa 9");
        assertThat(fake.last(chat).text()).contains("Không có việc số 9");
        say("/list");
        assertThat(fake.last(chat).text()).contains("Việc sắp tới (1)").contains("10:30 · Thứ Tư 16/12 (ngày mai) — Họp nhóm");
    }

    @Test
    void deleteButtonsAreBoundToCurrentBatchAndSingleUse() {
        say("nhắc tôi mai 8h đi học");
        say("nhắc tôi mai 9h họp nhóm");
        say("nhắc tôi mai 10h đi làm");
        say("/xoa 2");
        String old = buttonData(fake.last(chat), "🗑");
        say("/xoa 1 3");
        var prompt = fake.last(chat);
        assertThat(prompt.text()).contains("Đi học", "Đi làm").doesNotContain("Họp nhóm");
        press(old);
        assertThat(fake.acksTo(chat).getLast().append()).contains("hết hạn");
        press(buttonData(prompt, "❌"));
        say("/list");
        assertThat(fake.to(chat).reversed().get(2).text()).contains("Việc sắp tới (3)");
        say("/xoa 1 3");
        String yes = buttonData(fake.last(chat), "🗑");
        press(yes);
        assertThat(fake.acksTo(chat).getLast().append()).contains("Đã hủy 2");
        press(yes);
        assertThat(fake.acksTo(chat).getLast().append()).contains("hết hạn");
        say("/list");
        assertThat(fake.last(chat).text()).contains("Việc sắp tới (1)", "Họp nhóm");
    }

    @Test
    void editSpecificReminderFromListAndDaySearch() {
        say("nhắc tôi mai 8h đi học");
        say("nhắc tôi mai 9h họp nhóm");
        say("/list");
        var first = fake.to(chat).reversed().get(1);
        press(buttonData(first, "✏"));
        assertThat(fake.last(chat).text()).contains("sửa lịch");
        say("10h");
        assertThat(fake.last(chat).text()).contains("10:00", "Đi học");
        say("mai có việc gì?");
        var second = fake.to(chat).reversed().get(1);
        assertThat(second.text()).contains("09:00", "Họp nhóm");
        press(buttonData(second, "🗑"));
        assertThat(fake.last(chat).text()).contains("09:00", "xác nhận xóa");
        press(buttonData(fake.last(chat), "❌"));
        press(buttonData(second, "✏"));
        say("Họp lớp");
        assertThat(fake.last(chat).text()).contains("09:00", "Họp lớp");
    }

    @Test
    void unknownTimeAndPastAreExplained() {
        say("nộp bài");
        assertThat(fake.last(chat).text()).contains("chưa thấy thời gian");
        say("nhắc tôi hôm nay 8h họp");
        assertThat(fake.last(chat).text()).contains("đã qua");
    }

    @Test
    void blockedUserMarksFailed() {
        say("nhắc tôi 30 phút nữa gọi mẹ");
        fake.failFor(chat, ChannelException.Kind.BLOCKED);
        clock.advance(Duration.ofMinutes(31));
        scheduler.tick();
        assertThat(only().getStatus()).isEqualTo(Reminder.Status.FAILED);
        assertThat(accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, chat).orElseThrow().isBlocked()).isTrue();
    }

    @Test
    void temporaryErrorIsRetried() {
        say("nhắc tôi 30 phút nữa gọi mẹ");
        fake.failFor(chat, ChannelException.Kind.TEMPORARY);
        clock.advance(Duration.ofMinutes(31));
        scheduler.tick();
        Reminder r = only();
        assertThat(r.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(r.getAttempts()).isEqualTo(1);
        fake.clearFailures();
        clock.advance(Duration.ofMinutes(5));
        scheduler.tick();
        assertThat(reload(r).getStatus()).isEqualTo(Reminder.Status.SENT);
    }

    @Test
    void stuckReminderIsRecoveredAfterCrash() {
        say("nhắc tôi 30 phút nữa gọi mẹ");
        Reminder r = only();
        // Giả lập: server nhận việc (SENDING) rồi tắt đột ngột trước khi gửi
        clock.advance(Duration.ofMinutes(31));
        Reminder claimed = reload(r);
        claimed.claim(clock.instant());
        reminders.save(claimed);
        clock.advance(Duration.ofMinutes(6)); // quá 5 phút → coi là kẹt
        scheduler.tick();
        assertThat(reload(r).getStatus()).isEqualTo(Reminder.Status.SENT);
    }

    @Test
    void morningDigestListsTodaysReminders() {
        clock.set(Instant.parse("2026-12-15T16:00:00Z")); // 23:00 VN ngày 15
        say("nhắc tôi mai 9h họp nhóm");
        say("nhắc tôi mai 14h đá bóng");
        clock.set(Instant.parse("2026-12-16T00:01:00Z")); // 07:01 VN ngày 16
        digest.run();
        OutgoingMessage m = fake.last(chat);
        assertThat(m.text()).contains("Chào buổi sáng").contains("09:00 — Họp nhóm").contains("14:00 — Đá bóng");
        int count = fake.to(chat).size();
        digest.run(); // không gửi lần 2 trong ngày
        assertThat(fake.to(chat)).hasSize(count);
    }

    @Test
    void settingsCommands() {
        say("/tomtat 6:30");
        assertThat(fake.last(chat).text()).contains("06:30");
        say("/caidat");
        assertThat(fake.last(chat).text()).contains("Tóm tắt buổi sáng: 06:30").contains("Gói: Miễn phí");
        say("/tomtat tat");
        say("/caidat");
        assertThat(fake.last(chat).text()).contains("Tóm tắt buổi sáng: tắt");
    }
}
