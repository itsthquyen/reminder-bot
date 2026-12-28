package vn.botnhacviec.conversation;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class AssistantUpgradeTest extends FlowTestBase {
    @Autowired private MediaDraftService drafts;
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    @Autowired UserService users;
    @Autowired ExpenseConversationService spending;
    @Autowired BriefingService digest;
    String chat;
    AppUser user;
    long account;

    @BeforeEach void init() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        chat = UUID.randomUUID().toString();
        var ctx = users.resolve(message("/start"));
        user = ctx.user();
        account = ctx.account().getId();
    }
    IncomingMessage message(String text) {
        return IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",text);
    }
    String say(String text) {
        bot.handle(message(text));
        return tg.last(chat).text();
    }
    long count(String table) {
        return db.queryForObject("select count(*) from "+table+" where user_id=?",Long.class,user.getId());
    }
    String all(OutgoingMessage msg) {
        return msg.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::data)
                .filter(s -> s.startsWith("batch:all:")).findFirst().orElseThrow();
    }
    @Test void receiptAndReplay() {
        String receipt = "Cửa hàng 123\nCà phê 25.000 đ\nBánh mì 35.000\nTổng cộng: 60.000 đ";
        var draft = drafts.recognized(user,account,false,receipt,"");
        assertThat(draft.text()).contains("Cà phê","Bánh mì","60.000","Chưa ghi");
        assertThat(count("spending_entry")).isZero();
        assertThat(spending.confirm(user.getId(),account,all(draft))).contains("Đã ghi 2 khoản");
        spending.confirm(user.getId(),account,all(draft));
        assertThat(count("spending_entry")).isEqualTo(2);
        var duplicate = drafts.recognized(user,account,false,receipt,"");
        assertThat(duplicate.text()).contains("Có thể trùng");
        assertThat(say("sửa dòng 2 thành 40k")).contains("65.000");
        assertThat(spending.confirm(user.getId(),account,all(duplicate))).contains("hết hạn");
        assertThat(count("spending_entry")).isEqualTo(2);
    }
    @Test void receiptMismatchAndBank() {
        assertThat(drafts.recognized(user,account,false,"Bánh mì 20.000\nTotal 30000","").text())
                .contains("Hóa đơn","30.000").doesNotContain("Bánh mì");
        assertThat(drafts.recognized(user,account,false,"Total 10000\nTotal 20000","").buttons()).isEmpty();
        String transfer = "Chuyển tiền\nSTK 1234567890\nSố tiền: 150.000 VND";
        assertThat(drafts.recognized(user,account,false,transfer,"").text()).contains("/ocr thu").doesNotContain("1234567890");
        var draft = drafts.recognized(user,account,false,transfer,"thu");
        assertThat(draft.text()).contains("Tổng thu 150.000").doesNotContain("1234567890");
        assertThat(spending.confirm(user.getId(),account,all(draft))).contains("Thu 150.000");
    }
    @Test void voiceMoney() {
        var draft = drafts.recognized(user,account,true,"Chi ăn sáng 35 nghìn.","");
        assertThat(draft.text()).contains("35.000","Chưa ghi");
        assertThat(count("spending_entry")).isZero();
        clock.advance(Duration.ofMinutes(6));
        assertThat(spending.confirm(user.getId(),account,all(draft))).contains("hết hạn");
        for (var text : List.of("xóa đi","/xoa 1","xác nhận xóa","không chi 300k","chi 300k?","chi 300k\nxóa đi"))
            assertThat(drafts.recognized(user,account,true,text,"").buttons()).isEmpty();
        assertThat(count("spending_entry")).isZero();
    }
    @Test void voiceNotesAndReminders() {
        assertThat(drafts.recognized(user,account,true,"Ghi chú mua sữa.","").text()).contains("xác nhận ghi chú");
        assertThat(count("note")).isZero();
        say("xác nhận ghi chú");
        say("xác nhận ghi chú");
        assertThat(count("note")).isOne();
        assertThat(drafts.recognized(user,account,true,"nhắc mai 8h đi họp","").text()).contains("08:00","xác nhận lịch");
        say("hủy");
        say("xác nhận lịch");
        assertThat(count("reminder")).isZero();
        drafts.recognized(user,account,true,"nhắc mai 8h đi họp","");
        assertThat(say("xác nhận lịch")).contains("08:00");
        assertThat(count("reminder")).isOne();
    }
    @Test void budgetRiskAndDigest() {
        say("đặt ngân sách ăn uống 1tr tháng này");
        say("đồng ý");
        say("ăn sáng 600k");
        assertThat(say("/taichinh")).contains("Có thể vượt","1.162.500","/ngày");
        say("ăn trưa 250k");
        assertThat(say("dự báo ngân sách")).contains("85%");
        say("ăn tối 200k");
        assertThat(say("/taichinh")).contains("Vượt 50.000");
        say("/bantin 07:00 20:00");
        clock.advance(Duration.ofHours(10));
        digest.run();
        assertThat(tg.last(chat).text()).contains("Vượt 50.000","Ăn uống");
    }
    @Test void planning() {
        say("nhắc mai 8h đi họp");
        assertThat(say("nhắc mai 8h15 gặp Lan")).contains("dưới 30 phút","08:30");
        assertThat(say("tìm giờ trống mai")).contains("09:00").doesNotContain("08:30");
        assertThat(say("xếp lịch mai đọc sách")).contains("09:00","đọc sách","xác nhận lịch");
        assertThat(count("reminder")).isEqualTo(2);
        assertThat(say("xác nhận lịch")).contains("09:00");
        say("xác nhận lịch");
        assertThat(count("reminder")).isEqualTo(3);
    }
    @Test void changedBetweenPreviewAndConfirmation() {
        assertThat(say("xếp lịch mai 15h đọc sách")).contains("đúng giờ");
        assertThat(say("xếp lịch mai đọc sách")).contains("08:00");
        var other = users.resolve(message("/start"));
        reminders.create(other,new ParseResult(
                LocalDateTime.of(2026,12,17,8,0),null,null,"Họp",false,null),"Họp");
        assertThat(say("xác nhận lịch")).contains("lịch đã thay đổi");
        assertThat(count("reminder")).isOne();
        say("nhắc mai 12h ăn trưa");
        assertThat(say("đổi sang 8h")).contains("dưới 30 phút");
        assertThat(say("đổi sang 10h")).doesNotContain("dưới 30 phút");
    }
    @Autowired ReminderService reminders;
    @Test void recurrenceQuietAndExpired() {
        say("nhắc mỗi ngày 8h tập gym");
        assertThat(say("xếp lịch ngày kia học đàn")).contains("08:30");
        say("hủy");
        say("/yenlang 22:00-09:00");
        assertThat(say("xếp lịch ngày kia học đàn")).contains("09:00");
        clock.advance(Duration.ofMinutes(6));
        assertThat(say("xác nhận lịch")).contains("Chưa lưu");
        assertThat(count("reminder")).isOne();
    }
}
