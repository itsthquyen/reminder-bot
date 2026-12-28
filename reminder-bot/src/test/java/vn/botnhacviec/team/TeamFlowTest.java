package vn.botnhacviec.team;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage.Mention;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.team.domain.Task;
import vn.botnhacviec.team.repository.TaskRepository;
import vn.botnhacviec.team.rest.ShareController;
import vn.botnhacviec.team.service.TeamSummaryService;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Chế độ nhóm, liên kết tài khoản, Zalo (không có nút), trang web tiến độ. */
class TeamFlowTest extends FlowTestBase {

    private static final Instant START = Instant.parse("2026-12-15T03:00:00Z"); // 10:00 Thứ Ba 15/12 giờ VN

    @Autowired ConversationService conversation;
    @Autowired ReminderDispatchJob scheduler;
    @Autowired TeamSummaryService teamJobs;
    @Autowired TaskRepository tasks;
    @Autowired ReminderRepository reminders;
    @Autowired ChannelAccountRepository accounts;
    @Autowired ShareController share;
    @Autowired FakeChannelAdapter tg;
    @Autowired @Qualifier("fakeZalo") FakeChannelAdapter zalo;
    @Autowired MutableClock clock;

    private String group;
    private String a;
    private String b;

    @BeforeEach
    void setUp() {
        clock.set(START);
        long base = ThreadLocalRandom.current().nextLong(1_000_000, 1_000_000_000);
        group = "-100" + base;
        a = String.valueOf(base + 1);
        b = String.valueOf(base + 2);
    }

    // ------------------------------------------------------------------ tiện ích

    private void inGroup(String userId, String name, String username, String text, List<Mention> mentions) {
        conversation.handle(new IncomingMessage(Channel.TELEGRAM, userId, group, false, name, username, "Nhóm BTL",
                text, mentions, null, null, null, null, IncomingMessage.Event.MESSAGE));
    }

    private void inGroup(String userId, String name, String username, String text) {
        inGroup(userId, name, username, text, List.of());
    }

    private void botAdded() {
        conversation.handle(new IncomingMessage(Channel.TELEGRAM, a, group, false, "Minh", "minh", "Nhóm BTL",
                null, List.of(), null, null, null, null, IncomingMessage.Event.BOT_ADDED));
    }

    private static Mention at(String text, String token, String username, String userId, String name) {
        return new Mention(text.indexOf(token), token.length(), username, userId, name);
    }

    private Long userOf(Channel ch, String ext) {
        return accounts.findByChannelAndExternalUserId(ch, ext).orElseThrow().getUserId();
    }

    private Task onlyOpenTaskOf(String ext) {
        List<Task> list = tasks.findByAssigneeIdAndStatusOrderByDeadlineAscIdAsc(userOf(Channel.TELEGRAM, ext), Task.Status.TODO);
        assertThat(list).hasSize(1);
        return list.getFirst();
    }

    private static String button(OutgoingMessage m, String prefix) {
        return m.buttons().stream().flatMap(List::stream).filter(x -> x.label().startsWith(prefix))
                .findFirst().orElseThrow().data();
    }

    // ------------------------------------------------------------------ nhóm

    @Test
    void assignRemindInGroupThenPrivatelyAndComplete() {
        botAdded();
        assertThat(tg.last(group).text()).contains("Chào cả nhóm Nhóm BTL").contains("/giao");

        String handle = "nam" + b;
        inGroup(b, "Nam", handle, "/tiendo"); // Chưa nhắn riêng, tên độc lập với tài khoản trong các test khác.
        assertThat(tg.last(group).text()).contains("Tiến độ nhóm Nhóm BTL");

        String cmd = "/giao @" + handle + " làm slide thứ 5 20h";
        inGroup(a, "Minh", "minh", cmd, List.of(at(cmd, "@" + handle, handle, null, null)));
        String reply = tg.last(group).text();
        assertThat(reply).contains("cho @" + handle + ": Làm slide").contains("Hạn: 20:00 · Thứ Năm 17/12")
                .contains("trước 1 ngày và 2 giờ").contains("chưa nhắn riêng");

        Task task = onlyOpenTaskOf(b);
        assertThat(task.getDeadline()).isEqualTo(Instant.parse("2026-12-17T13:00:00Z"));
        assertThat(reminders.findByGroupTaskIdAndStatus(task.getId(), Reminder.Status.PENDING)).hasSize(2);

        // Trước 1 ngày: Nam chưa nhắn riêng → nhắc trong nhóm, gọi tên
        clock.set(Instant.parse("2026-12-16T13:00:05Z"));
        scheduler.tick();
        assertThat(tg.last(group).text()).startsWith("📌 @" + handle + " ơi!").contains("Làm slide (nhóm Nhóm BTL)");

        // Nam nhắn /start riêng → lần nhắc sau (trước 2 giờ) gửi riêng
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, b, b, true, "Nam", "/start").withUsername(handle));
        clock.set(Instant.parse("2026-12-17T11:00:05Z"));
        scheduler.tick();
        OutgoingMessage due = tg.last(b);
        assertThat(due.text()).contains("Đến giờ: Làm slide (nhóm Nhóm BTL)").contains("Còn 2 giờ nữa");

        // Bấm Xong trong chat riêng → việc xong + báo nhóm
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, b, b, "Nam", "cb", button(due, "✔️"), "9", due.text()));
        assertThat(tasks.findById(task.getId()).orElseThrow().getStatus()).isEqualTo(Task.Status.DONE);
        assertThat(tg.last(group).text()).contains("✅ @" + handle + " đã xong #" + task.getId());
    }

    @Test
    void deadlineFocusIsPersonalWithinGroup() {
        botAdded();
        inGroup(a,"Minh","minh","/giao viết báo cáo mai 9h");
        var old=onlyOpenTaskOf(a);
        inGroup(b,"Lan","lan","/doi_han mai 11h");
        assertThat(onlyOpenTaskOf(a).getDeadline()).isEqualTo(old.getDeadline());
        inGroup(a,"Minh","minh","/doi_han mai 15h");
        assertThat(tg.last(group).text()).contains("Đã dời hạn");
        assertThat(onlyOpenTaskOf(a).getDeadline()).isEqualTo(old.getDeadline().plusSeconds(21600));
    }

    @Test
    void permissionsProgressAndCancel() {
        botAdded();
        inGroup(a, "Minh", "minh", "/giao viết báo cáo mai 9h"); // tự nhận việc
        Task t = onlyOpenTaskOf(a);
        assertThat(t.getTitle()).isEqualTo("Viết báo cáo");

        String c = String.valueOf(Long.parseLong(b) + 5);
        inGroup(c, "Lan", null, "/xong " + t.getId());
        assertThat(tg.last(group).text()).contains("Chỉ người được giao");

        inGroup(a, "Minh", "minh", "/tiendo");
        assertThat(tg.last(group).text()).contains("⏳ #" + t.getId() + " Viết báo cáo — @minh");

        inGroup(a, "Minh", "minh", "/xong " + t.getId());
        assertThat(tg.last(group).text()).contains("✅ @minh đã xong #" + t.getId());
        inGroup(a, "Minh", "minh", "/huyviec " + t.getId());
        assertThat(tg.last(group).text()).contains("đã đóng rồi");
        inGroup(a, "Minh", "minh", "/xong 999999999");
        assertThat(tg.last(group).text()).contains("Không có việc #999999999");
    }

    @Test
    void assignByTextMentionForUserWithoutUsername() {
        botAdded();
        String lan = String.valueOf(Long.parseLong(b) + 7);
        String cmd = "/giao Lan viết báo cáo mai 9h";
        inGroup(a, "Minh", "minh", cmd, List.of(at(cmd, "Lan", null, lan, "Lan")));
        assertThat(tg.last(group).text()).contains("cho Lan: Viết báo cáo");
        ChannelAccount acc = accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, lan).orElseThrow();
        assertThat(acc.isDmOpen()).isFalse();
    }

    @Test
    void unknownUsernameIsExplained() {
        botAdded();
        String cmd = "/giao @khongquen làm slide mai 9h";
        inGroup(a, "Minh", "minh", cmd, List.of(at(cmd, "@khongquen", "khongquen", null, null)));
        assertThat(tg.last(group).text()).contains("chưa biết @khongquen");
    }

    @Test
    void overdueIsReportedOnce() {
        botAdded();
        inGroup(a, "Minh", "minh", "/giao nộp bài 30 phút nữa");
        Task t = onlyOpenTaskOf(a);
        clock.advance(Duration.ofMinutes(31));
        teamJobs.notifyOverdue();
        assertThat(tg.last(group).text()).contains("#" + t.getId()).contains("đã quá hạn");
        int count = tg.to(group).size();
        teamJobs.notifyOverdue();
        assertThat(tg.to(group)).hasSize(count);
    }

    @Test
    void weeklySummaryOnSundayEvening() {
        botAdded();
        inGroup(a, "Minh", "minh", "/giao làm slide mai 9h");
        Task t = onlyOpenTaskOf(a);
        inGroup(a, "Minh", "minh", "/xong " + t.getId());
        inGroup(a, "Minh", "minh", "/giao viết báo cáo thứ 3 tuần sau 9h");

        clock.set(Instant.parse("2026-12-20T12:00:00Z")); // 19:00 Chủ nhật → chưa tới giờ
        teamJobs.weeklySummaries();
        assertThat(tg.last(group).text()).doesNotContain("Tổng kết tuần");

        clock.set(Instant.parse("2026-12-20T13:05:00Z")); // 20:05 Chủ nhật
        teamJobs.weeklySummaries();
        assertThat(tg.last(group).text()).contains("Tổng kết tuần").contains("Đã xong: 1 việc")
                .contains("Còn lại: 1 việc").contains("@minh: 1 việc");
        int count = tg.to(group).size();
        teamJobs.weeklySummaries();
        assertThat(tg.to(group)).hasSize(count);
    }

    @Test
    void shareLinkShowsProgress() {
        botAdded();
        inGroup(a, "Minh", "minh", "/giao làm slide mai 9h");
        inGroup(a, "Minh", "minh", "/web");
        Matcher m = Pattern.compile("https://bot\\.example\\.com/p/([A-Za-z0-9_-]+)").matcher(tg.last(group).text());
        assertThat(m.find()).isTrue();
        var res = share.data(m.group(1));
        assertThat(res.getStatusCode().value()).isEqualTo(200);
        assertThat(res.getBody().group()).isEqualTo("Nhóm BTL");
        assertThat(res.getBody().tasks()).extracting(ShareController.TaskView::title).contains("Làm slide");
        assertThat(share.page(m.group(1)).getStatusCode().value()).isEqualTo(200);
        assertThat(share.data("khong-ton-tai").getStatusCode().value()).isEqualTo(404);

        clock.advance(Duration.ofDays(8)); // hết hạn
        assertThat(share.data(m.group(1)).getStatusCode().value()).isEqualTo(404);
    }

    // ------------------------------------------------------------------ liên kết + Zalo

    @Test
    void linkTelegramWithZalo() {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, a, a, true, "Minh", "nhắc tôi mai 8h nộp bài"));
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, a, a, true, "Minh", "/lienket"));
        Matcher m = Pattern.compile("(\\d{6})").matcher(tg.last(a).text());
        assertThat(m.find()).isTrue();

        String z = "z" + a;
        conversation.handle(IncomingMessage.text(Channel.ZALO, z, z, true, null, "/lienket 000000x"));
        assertThat(zalo.last(z).text()).contains("Mã không đúng");
        conversation.handle(IncomingMessage.text(Channel.ZALO, z, z, true, null, "/lienket " + m.group(1)));
        assertThat(zalo.last(z).text()).contains("Đã liên kết");
        assertThat(userOf(Channel.ZALO, z)).isEqualTo(userOf(Channel.TELEGRAM, a));

        conversation.handle(IncomingMessage.text(Channel.ZALO, z, z, true, null, "/list"));
        assertThat(zalo.last(z).text()).contains("Nộp bài");
    }

    @Test
    void missingZaloMessageIdRequiresSingleUseCode() {
        String z="z"+b;
        conversation.handle(IncomingMessage.text(Channel.ZALO,z,z,true,null,"ăn trưa 50k"));
        var code=java.util.regex.Pattern.compile("xác nhận [0-9]{6}").matcher(zalo.last(z).text());
        assertThat(code.find()).isTrue();
        for(int i=0;i<2;i++) conversation.handle(IncomingMessage.text(Channel.ZALO,z,z,true,null,code.group()));
        conversation.handle(IncomingMessage.text(Channel.ZALO,z,z,true,null,"tổng chi hôm nay"));
        assertThat(zalo.last(z).text()).contains("50.000 đ","1 khoản");
    }

    @Test
    void zaloUsesNumberedChoicesInsteadOfButtons() {
        String z = "z" + b;
        conversation.handle(IncomingMessage.text(Channel.ZALO, z, z, true, null, "nhắc tôi 30 phút nữa uống nước"));
        OutgoingMessage created = zalo.last(z);
        assertThat(created.buttons()).isEmpty();
        assertThat(created.text()).contains("Trả lời bằng số: 1 = ✏️ Sửa · 2 = 🗑️ Xóa");

        clock.advance(Duration.ofMinutes(31));
        scheduler.tick();
        assertThat(zalo.last(z).text()).contains("Đến giờ: Uống nước")
                .contains("1 = ✔️ Xong · 2 = ⏰ +10 phút · 3 = ⏰ +1 giờ · 4 = 📅 Mai");

        conversation.handle(IncomingMessage.text(Channel.ZALO, z, z, true, null, "2"));
        assertThat(zalo.acksTo(z).getLast().append()).startsWith("⏰ Nhắc lại lúc");
        Long uid = userOf(Channel.ZALO, z);
        Reminder r = reminders.findAll().stream().filter(x -> x.getUserId().equals(uid)).findFirst().orElseThrow();
        assertThat(r.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(r.getSnoozeCount()).isEqualTo(1);
    }
}
