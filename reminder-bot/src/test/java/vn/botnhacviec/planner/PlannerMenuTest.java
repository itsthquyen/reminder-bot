package vn.botnhacviec.planner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerArea;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.service.PlannerService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teamfund.service.TeamFundService;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Menu, câu hỏi từng bước, nút Lưu/Đổi giờ/Hủy và Hoàn tác của /plan, đi qua đúng cuộc trò chuyện. */
class PlannerMenuTest extends FlowTestBase {

    private static final Instant NOW = Instant.parse("2026-12-16T03:00:00Z"); // thứ Tư, 10:00 giờ Việt Nam

    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired @Qualifier("fakeZalo") private FakeChannelAdapter fakeZalo;
    @Autowired private MutableClock clock;
    @Autowired private UserService users;
    @Autowired private TeamService team;
    @Autowired private TeamPollService polls;
    @Autowired private TeamFundService funds;
    @Autowired private PlannerService planner;
    @Autowired private ReminderRepository reminders;
    @Autowired private CryptoService crypto;
    @Autowired private JdbcTemplate db;

    private String chat;
    private String room;
    private UserContext me;
    private UserContext friend;
    private Workspace group;

    @BeforeEach
    void people() {
        clock.set(NOW);
        chat = UUID.randomUUID().toString();
        room = "-" + chat;
        me = users.resolve(Channel.TELEGRAM, chat, chat, "An");
        String other = UUID.randomUUID().toString();
        friend = users.resolve(Channel.TELEGRAM, other, other, "Lan");
        group = team.ensureGroup(Channel.TELEGRAM, room, "Nhà", me.user());
        team.ensureGroup(Channel.TELEGRAM, room, "Nhà", friend.user());
    }

    private OutgoingMessage say(String text) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat);
    }

    private OutgoingMessage press(String data) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", "tin cũ"));
        return telegram.last(chat);
    }

    private OutgoingMessage inRoom(UserContext who, String text, String data) {
        clock.advance(Duration.ofSeconds(3));
        String id = who.account().getExternalUserId();
        bot.handle(data == null ? IncomingMessage.text(Channel.TELEGRAM, id, room, false, "An", text).withSourceId(UUID.randomUUID().toString())
                : IncomingMessage.callback(Channel.TELEGRAM, id, room, "An", UUID.randomUUID().toString(), data, "1", "tin cũ").asPrivate(false));
        return telegram.last(room);
    }

    private static List<String> labels(OutgoingMessage m) {
        return m.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::label).toList();
    }

    private static String data(OutgoingMessage m, String label) {
        return m.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst()
                .orElseThrow(() -> new AssertionError("Không có nút " + label + " trong " + m)).data();
    }

    private OutgoingMessage tap(String label) {
        return press(data(telegram.last(chat), label));
    }

    private List<Reminder> pending() {
        return reminders.findPersonal(me.user().getId(), Reminder.Status.PENDING);
    }

    private void typed(String command) {
        String text = planner.answer(me, null, chat, "/plan " + command);
        assertThat(text).as(command).startsWith("Xem trước");
        assertThat(planner.answer(me, null, chat, "/plan " + text.split("\n/plan ")[1])).startsWith("Đã lưu");
    }

    /** Điều kiện hoàn thành của đợt 2: người mới đặt hẹn 45 phút rồi dời nó, không cần biết lệnh nào. */
    @Test
    void newcomerBooksAndMovesAnAppointmentWithButtonsOnly() {
        assertThat(labels(say("/plan"))).anyMatch(l -> l.contains("Đặt cuộc hẹn")).anyMatch(l -> l.contains("Lịch"));
        assertThat(tap("Đặt cuộc hẹn").text()).contains("bước 1/4");
        assertThat(say("Gặp khách").text()).contains("bước 2/4", "Ngày nào");
        assertThat(tap("Mai").text()).contains("bước 3/4");
        assertThat(tap("09:00").text()).contains("bước 4/4");
        var preview = tap("45 phút");
        assertThat(preview.text()).contains("Xem trước", "Gặp khách", "09:00 → 09:45 17/12/2026").doesNotContain("/plan", "2026-12");
        assertThat(labels(preview)).contains("✅ Lưu", "🕒 Đổi giờ", "✖️ Hủy");
        assertThat(pending()).isEmpty();
        assertThat(tap("Lưu").text()).startsWith("Đã lưu");
        assertThat(pending()).hasSize(1);
        assertThat(pending().getFirst().getDurationMinutes()).isEqualTo(45);

        say("/plan");
        press("plan:c:LICH:0:0");
        assertThat(labels(tap("Dời một lịch"))).anyMatch(l -> l.contains("Gặp khách") && l.contains("09:00"));
        tap("Gặp khách");
        tap("Ngày kia");
        assertThat(tap("14:00").text()).contains("14:00 18/12/2026");
        tap("Lưu");
        assertThat(pending()).singleElement().satisfies(r -> assertThat(r.getEventAt()).isEqualTo(Instant.parse("2026-12-18T07:00:00Z")));
    }

    @Test
    void retimeFromPreviewKeepsEverythingElse() {
        say("Mai 9h gặp khách khoảng một tiếng");
        assertThat(tap("Đổi giờ").text()).contains("Ngày nào");
        assertThat(say("thứ 6").text()).contains("mấy giờ");
        assertThat(say("3h chiều").text()).contains("15:00 → 16:00 18/12/2026", "gặp khách");
        tap("Lưu");
        assertThat(pending()).singleElement().satisfies(r -> assertThat(r.getDurationMinutes()).isEqualTo(60));
    }

    @Test
    void doubleTapSavesOnceAndKeepsTheSavedMessage() {
        say("Mai 9h gặp khách khoảng một tiếng");
        String save = data(telegram.last(chat), "Lưu");
        press(save);
        assertThat(press(save).text()).contains("đã dùng rồi");
        assertThat(pending()).hasSize(1);
    }

    @Test
    void buttonsOfAnOlderPreviewDoNotTouchTheNewOne() {
        var old = say("Mai 9h gặp khách khoảng một tiếng");
        var fresh = say("Mai 14h họp khoảng một tiếng");
        assertThat(press(data(old, "Hủy")).text()).contains("đã dùng rồi");
        assertThat(press(data(old, "Lưu")).text()).contains("đã dùng rồi");
        assertThat(press(data(fresh, "Lưu")).text()).startsWith("Đã lưu");
        assertThat(pending()).singleElement().satisfies(r -> assertThat(r.getContent()).isEqualTo("họp"));
    }

    @Test
    void changedDataAsksForAnotherLook() {
        say("/plan việc|báo giá|15");
        var preview = telegram.last(chat);
        db.update("insert into planner_board(workspace_id,revision,payload) values(?,1,?)", me.personal().getId(), crypto.encryptText("{}"));
        var refused = press(data(preview, "Lưu"));
        assertThat(refused.text()).contains("Dữ liệu đã đổi");
        assertThat(tap("Xem lại").text()).startsWith("Xem trước");
        assertThat(tap("Lưu").text()).startsWith("Đã lưu");
    }

    @Test
    void undoRemovesTheNewAppointment() {
        say("Mai 9h gặp khách khoảng một tiếng");
        String undo = data(tap("Lưu"), "Hoàn tác");
        assertThat(press(undo).text()).contains("Đã hoàn tác");
        assertThat(pending()).isEmpty();
        assertThat(press(undo).text()).contains("Hết hạn hoàn tác");
    }

    @Test
    void undoRestoresMovedReminderAndBoard() {
        typed("hẹn|mai 09:00|45|họp|10");
        var before = pending().getFirst();
        say("/plan dời|" + before.getId() + "|mai 15:00");
        tap("Lưu");
        assertThat(tap("Hoàn tác").text()).contains("Đã hoàn tác");
        assertThat(pending()).singleElement().satisfies(r -> {
            assertThat(r.getEventAt()).isEqualTo(before.getEventAt());
            assertThat(r.getFireAt()).isEqualTo(before.getFireAt());
            assertThat(r.getDurationMinutes()).isEqualTo(45);
        });
        typed("việc|gọi|10");
        say("/plan việc|xong|gọi");
        tap("Lưu");
        assertThat(say("/plan việc").text()).contains("✓");
        say("/plan việc|thêm nữa|5");
        tap("Lưu");
        tap("Hoàn tác");
        assertThat(say("/plan việc").text()).contains("gọi").doesNotContain("thêm nữa");
    }

    @Test
    void undoIsRefusedAfterALaterChangeAndExpires() {
        say("Mai 9h gặp khách khoảng một tiếng");
        String undo = data(tap("Lưu"), "Hoàn tác");
        var r = pending().getFirst();
        r.schedule(r.getEventAt().plusSeconds(3600), r.getFireAt().plusSeconds(3600));
        reminders.save(r);
        assertThat(press(undo).text()).contains("Dữ liệu đã đổi");
        assertThat(pending()).hasSize(1);

        say("/plan việc|đọc sách|15");
        String later = data(tap("Lưu"), "Hoàn tác");
        clock.advance(Duration.ofMinutes(11));
        assertThat(press(later).text()).contains("Hết hạn");
        assertThat(say("/plan việc").text()).contains("đọc sách");
    }

    @Test
    void moneyHasNoUndoButton() {
        say("/plan");
        press("plan:c:TIEN:0:0");
        tap("Đặt cọc");
        say("Shop");
        assertThat(say("nhiều lắm").text()).contains("chưa đọc được số tiền", "bước 2/2");
        assertThat(say("500.000").text()).contains("500000");
        assertThat(labels(tap("Lưu"))).noneMatch(l -> l.contains("Hoàn tác"));
        assertThat(db.queryForObject("select delta from planner_cash where user_id=?", Long.class, me.user().getId())).isEqualTo(-500000L);
    }

    @Test
    void stoppingAndChangingSubjectLeaveNothingBehind() {
        press("plan:a:hen:0");
        assertThat(say("thôi").text()).contains("Đã dừng");
        press("plan:a:hen:0");
        say("/list");
        assertThat(say("ăn trưa 50k").text()).doesNotContain("bước");
        press("plan:a:hen:0");
        say("📋 Việc sắp tới");
        assertThat(say("ăn tối 60k").text()).doesNotContain("bước");
        press("plan:a:hen:0");
        clock.advance(Duration.ofMinutes(11));
        assertThat(say("ăn khuya 70k").text()).doesNotContain("bước");
        assertThat(pending()).isEmpty();
    }

    @Test
    void optionalStepsCanBeSkippedAtOnce() {
        press("plan:a:viec:0");
        assertThat(labels(say("sửa quạt"))).contains("Bỏ qua", "Vậy đủ rồi");
        assertThat(tap("Vậy đủ rồi").text()).startsWith("Xem trước").contains("sửa quạt");
        assertThat(tap("Làm lại").text()).contains("bước 1/5");
        say("sửa đèn");
        tap("Bỏ qua");
        tap("Gấp");
        say("bỏ qua");
        assertThat(say("nhà cửa").text()).startsWith("Xem trước").contains("sửa đèn", "ưu tiên 1", "nha cua");
    }

    @Test
    void namesAreFoundByTypingPartOfThem() {
        for (int i = 1; i <= 8; i++) typed("việc|báo giá " + i + "|10");
        typed("việc|gọi Lan|10");
        press("plan:a:xongviec:0");
        assertThat(labels(telegram.last(chat))).noneMatch(l -> l.equals("gọi Lan"));
        assertThat(labels(say("báo giá"))).hasSize(7);
        assertThat(say("khác hẳn").text()).contains("Không có mục nào tên như vậy");
        assertThat(say("lan").text()).startsWith("Xem trước").contains("gọi Lan");
    }

    @Test
    void separatorsInAnswersCannotAddFields() {
        press("plan:a:viec:0");
        say("sửa|quạt {1}\n99");
        assertThat(tap("Vậy đủ rồi").text()).contains("sửa quạt {1} 99");
    }

    @Test
    void groupStepsBelongToTheirAuthor() {
        assertThat(labels(inRoom(me, "/plan", null))).anyMatch(l -> l.contains("Nhóm")).noneMatch(l -> l.contains("Tiền"));
        assertThat(labels(inRoom(friend, null, "plan:c:NHOM:0:0"))).noneMatch(l -> l.contains("Mở ca"));
        assertThat(inRoom(friend, null, "plan:a:moca:0").text()).contains("Không có quyền");
        assertThat(inRoom(me, null, "plan:a:moca:0").text()).contains("bước 1/5", "/plan");
        assertThat(inRoom(me, "/plan trực", null).text()).contains("bước 2/5");
        String tomorrow = data(telegram.last(room), "Mai");
        assertThat(inRoom(friend, null, tomorrow).text()).contains("đã dùng rồi");
        inRoom(me, null, tomorrow);
        inRoom(me, "/plan 8h", null);
        inRoom(me, "/plan 90", null);
        assertThat(inRoom(me, "/plan 2", null).text()).startsWith("Xem trước").contains("trực", "08:00 → 09:30 17/12/2026");
        String save = data(telegram.last(room), "Lưu");
        assertThat(inRoom(friend, null, save).text()).contains("đã dùng rồi");
        assertThat(inRoom(me, null, save).text()).startsWith("Đã lưu");
        // Nói chuyện bình thường trong nhóm thì bot vẫn im lặng
        int sent = telegram.to(room).size();
        inRoom(me, null, "plan:a:moca:0");
        clock.advance(Duration.ofSeconds(1));
        inRoom(me, "tối nay ăn gì nhỉ", null);
        assertThat(telegram.to(room)).hasSize(sent + 1);
    }

    @Test
    void groupIsChosenByNameInPrivateChat() {
        say("/plan");
        assertThat(tap("Nhóm").text()).contains("Nhóm nào");
        assertThat(tap("Nhà").text()).contains("Nhà");
        tap("Mở ca");
        say("trực");
        tap("Mai");
        tap("08:00");
        tap("1 tiếng");
        tap("1");
        assertThat(tap("Lưu").text()).startsWith("Đã lưu");
        tap("Hoàn tác");
        assertThat(planner.answer(me, null, chat, "/plan @" + group.getId() + " 108")).doesNotContain("08:00");
        db.update("delete from workspace_member where workspace_id=? and user_id=?", group.getId(), me.user().getId());
        assertThat(press("plan:a:dsca:" + group.getId()).text()).contains("Không có quyền");
        assertThat(press("plan:c:NHOM:" + group.getId() + ":0").text()).contains("Không có quyền");
    }

    @Test
    void zaloAnswersByNumber() {
        String zalo = UUID.randomUUID().toString();
        for (String text : List.of("/plan", "1", "Gặp khách", "2", "9h", "45 phút")) zalo(zalo, text);
        assertThat(fakeZalo.last(zalo).text()).contains("Xem trước", "09:00 → 09:45 17/12/2026", "1 = ✅ Lưu").doesNotContain("/plan lưu");
        zalo(zalo, "1");
        assertThat(fakeZalo.last(zalo).text()).startsWith("Đã lưu");
    }

    private void zalo(String id, String text) {
        clock.advance(Duration.ofSeconds(3));
        bot.handle(IncomingMessage.text(Channel.ZALO, id, id, true, "Bình", text).withSourceId(UUID.randomUUID().toString()));
    }

    @Test
    void startOffersARealReminderInOneTap() {
        say("/start");
        assertThat(labels(telegram.last(chat))).hasSize(2);
        tap("uống nước");
        assertThat(pending()).singleElement().satisfies(r -> assertThat(r.getContent()).containsIgnoringCase("uống nước"));
    }

    @Test
    void brokenButtonDataIsHarmless() {
        for (String data : List.of("plan:", "plan:a", "plan:a:khongco:0", "plan:c:XYZ:0:0", "plan:c:LICH:abc:0", "plan:o:x:0:0", "plan:s:0", "plan:s:999999:x", "plan:u:0:x", "plan:c:NHOM:-5:0"))
            assertThat(press(data).text()).as(data).isNotBlank();
        assertThat(pending()).isEmpty();
    }

    /** Đi hết mọi việc trong menu: mỗi bước có câu trả lời hợp lệ thì phải ra kết quả, không được báo sai định dạng. */
    @TestFactory
    Stream<DynamicTest> everyActionReachesAResult() {
        return Arrays.stream(PlannerArea.values()).flatMap(a -> PlannerActions.in(a).stream()).map(action -> DynamicTest.dynamicTest(action.key(), () -> {
            people();
            seed(action);
            long scope = action.area() == PlannerArea.NHOM ? group.getId() : 0;
            var shown = press("plan:a:" + action.key() + ":" + scope);
            for (PlannerField field : action.fields()) {
                assertThat(shown.text()).as("%s trước câu “%s”", action.key(), field.question()).contains(field.question());
                assertThat(labels(shown)).hasSizeLessThanOrEqualTo(9);
                assertThat(shown.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::data)).allMatch(d -> d.getBytes().length <= 64);
                shown = answer(action, field, shown);
            }
            assertThat(shown.text()).as(action.key()).doesNotContain("Sai định dạng", "Chưa lưu", " · bước ", "không có quyền", "Không có quyền");
            if (shown.text().startsWith("Xem trước")) assertThat(tap("Lưu").text()).as(action.key()).startsWith("Đã lưu");
        }));
    }

    private OutgoingMessage answer(PlannerAction action, PlannerField field, OutgoingMessage shown) {
        String said = switch (field.ask()) {
            case TEXT -> switch (action.key()) {
                case "choan", "dontre", "aidon", "duphong", "oknuoi", "okdon" -> "Mít";
                case "xemds" -> "chợ";
                default -> "mục mới";
            };
            case NAME -> "đặt vé";
            case ITEMS -> action.key().equals("cakip") ? "08:00-16:00, 20:00-06:00, -" : "áo*, kính";
            case PAIRS -> switch (action.key()) {
                case "tach" -> "đồ ăn 350k, đồ nhà 150k";
                case "nguoc" -> "đóng gói trước 1 ngày, nhập hàng trước 3 ngày";
                case "sogia" -> "750g 90k, 1kg 115k";
                default -> "gạo 400g, thịt 300g";
            };
            case MONEY -> action.key().equals("tach") ? "500k" : "50 nghìn";
            case AMOUNT -> "400g";
            case DAY -> action.fields().stream().filter(f -> f.ask() == field.ask()).toList().indexOf(field) == 1 ? "ngày kia" : "mai";
            case TIME -> action.key().equals("khung") && field.question().contains("Kết thúc") ? "17h30" : action.key().equals("rieng") ? "11h" : "9h";
            default -> null;
        };
        if (action.key().equals("sau") && field.question().contains("trước")) said = "gửi";
        if (action.key().equals("sau") && !field.question().contains("trước")) said = "gọi";
        if (action.key().equals("doica") && field.question().contains("lấy ca")) said = "chiều";
        if (action.key().equals("doica") && field.question().contains("với ai")) said = "Lan";
        if (action.key().equals("moso")) said = field.question().contains("tháng") || field.question().contains("Tháng") ? "11/2026" : "bổ sung";
        return said == null ? press(shown.buttons().getFirst().getFirst().data()) : say(said);
    }

    private void seed(PlannerAction action) {
        String at = "@" + group.getId() + " ";
        switch (action.key()) {
            case "doi", "dem", "loat" -> typed("hẹn|mai 14:00|30|họp");
            case "rieng" -> reminder(true, NOW.plusSeconds(86400));
            case "quahan" -> {
                var r = reminder(false, NOW.minusSeconds(3600));
                r.markSent(NOW);
                reminders.save(r);
            }
            case "ngatlich" -> typed("117|thêm|máy cũ");
            case "xongviec", "tap", "cho", "ranh", "tai", "nhatky" -> typed("việc|gọi|10|1|mai");
            case "sau" -> { typed("việc|gọi"); typed("việc|gửi"); }
            case "phien" -> { typed("việc|gọi|10"); typed("85|gọi|25"); }
            case "danhan" -> { typed("việc|gọi"); typed("84|gọi|Lan|mai"); }
            case "luumau" -> typed("việc|gọi|10|1|mai|team");
            case "taomau" -> { typed("việc|gọi|10|1|mai|team"); typed("82|lưu|team"); }
            case "nhancoc" -> typed("88|shop|500k");
            case "nhanung" -> typed("93|bút|500k");
            case "hoan" -> entry("ăn trưa", 500000, null);
            case "ghep" -> { entry("ăn trưa", 500000, null); entry("cơm", 500000, null); }
            case "bodukien" -> typed("95|thu|lương|mai|5tr");
            case "quyettoan" -> {
                db.update("insert into spending_trip(user_id,title_enc) values(?,?)", me.user().getId(), crypto.encryptText("Đà Nẵng"));
                entry("vé", 500000, db.queryForObject("select max(id) from spending_trip where user_id=?", Long.class, me.user().getId()));
            }
            case "moso" -> typed("97|2026-11");
            case "dungkho", "themkho", "nguong" -> typed("98|gạo|3|5kg");
            case "xemmon", "thucdon" -> typed("100|cơm|2|gạo:400g");
            case "timdo" -> typed("104|B3|kho|sách,bút");
            case "xephanhly", "xemhanhly" -> typed("105|biển|2|áo*,kính");
            case "nhanca" -> typed(at + "108|trực|mai 08:00|60|2");
            case "boca" -> { typed(at + "108|trực|mai 08:00|60|2"); typed(at + "108|trực|nhận"); }
            case "hang" -> { typed(at + "108|trực|mai 08:00|60|1"); byFriend(at + "108|trực|nhận"); }
            case "doica", "nhandoi" -> {
                typed(at + "108|sáng|mai 08:00|60|1");
                typed(at + "108|chiều|mai 14:00|60|1");
                typed(at + "108|sáng|nhận");
                byFriend(at + "108|chiều|nhận");
                if (action.key().equals("nhandoi")) byFriend(at + "109|chiều|sáng|" + me.user().getId());
            }
            case "chot" -> polls.create(group.getId(), me.user().getId(), "Nơi họp", List.of("Đà Nẵng", "Huế"));
            case "xemchot", "giao" -> { polls.create(group.getId(), me.user().getId(), "Nơi họp", List.of("Đà Nẵng", "Huế")); typed(at + "111|B|đông nhất"); }
            case "chiquy", "nguongquy", "capduyet", "duyet" -> {
                var fund = funds.create(group.getId(), me.user().getId(), "Quỹ", 0, null, LocalDate.of(2026, 12, 16));
                if (action.key().equals("duyet")) {
                    funds.add(fund.fund(), vn.botnhacviec.teamfund.constants.FundEntryKind.OPENING, vn.botnhacviec.teamfund.constants.FundEntryStatus.DONE, null, 900000, "góp", LocalDate.of(2026, 12, 16), me.user().getId());
                    typed(at + "113|bóng|100k");
                }
            }
            case "choan", "oknuoi", "moinuoi" -> {
                typed(at + "106|Mít|mời|" + me.user().getId());
                if (action.key().equals("choan")) typed(at + "106|Mít|đồng ý");
            }
            case "dontre", "aidon", "duphong", "okdon" -> {
                typed(at + "107|Mít|mời|" + me.user().getId());
                if (!action.key().equals("okdon")) typed(at + "107|Mít|đồng ý");
            }
            case "xemds", "thuquyen" -> typed(at + "114|chợ|" + me.user().getId() + "|+3|gạo");
            case "lsnhom" -> typed(at + "108|trực|mai 08:00|60|2");
            default -> { }
        }
    }

    private void byFriend(String command) {
        String from = friend.account().getExternalUserId();
        String text = planner.answer(friend, null, from, "/plan " + command);
        assertThat(planner.answer(friend, null, from, "/plan " + text.split("\n/plan ")[1])).as(command).startsWith("Đã lưu");
    }

    private Reminder reminder(boolean repeating, Instant at) {
        return reminders.save(new Reminder(me.personal().getId(), me.user().getId(), me.account().getId(), "học", null, at, at,
                repeating ? Recurrence.daily(LocalTime.of(10, 0)) : null, null, NOW));
    }

    private void entry(String label, long amount, Long trip) {
        db.update("insert into spending_entry(user_id,trip_id,spent_on,label_enc,amount) values(?,?,?,?,?)",
                me.user().getId(), trip, LocalDate.of(2026, 12, 16), crypto.encryptText(label), amount);
    }
}
