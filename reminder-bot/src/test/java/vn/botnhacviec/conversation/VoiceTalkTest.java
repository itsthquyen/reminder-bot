package vn.botnhacviec.conversation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.conversation.service.SpokenQuestionService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.service.UserService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Chữ nhận từ giọng nói: chỉ đọc thì trả lời ngay, có ghi thì luôn đọc lại và chờ xác nhận. */
class VoiceTalkTest extends FlowTestBase {
    @Autowired private MediaDraftService drafts;
    @Autowired private SpokenQuestionService spokenQuestions;
    @Autowired JdbcTemplate db;
    @Autowired ConversationService bot;
    @Autowired UserService users;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    private String chat;
    private AppUser user;
    private long account;

    @BeforeEach void init() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        chat = UUID.randomUUID().toString();
        var ctx = users.resolve(message("/start"));
        user = ctx.user();
        account = ctx.account().getId();
    }
    private IncomingMessage message(String text) { return IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text); }
    private String say(String text) { bot.handle(message(text)); return tg.last(chat).text(); }
    private OutgoingMessage voice(String text) { return drafts.recognized(user, account, true, text, ""); }
    private long count(String table) { return db.queryForObject("select count(*) from " + table + " where user_id=?", Long.class, user.getId()); }

    @Test void moneyIsAlwaysReadBackFirst() {
        assertThat(voice("Hôm qua đi siêu thị hết một triệu không trăm năm mươi nghìn.").text()).contains("1.050.000", "15/12/2026", "Chưa ghi");
        assertThat(voice("Ờ, mua váy 450 nghìn à không 400 nghìn nhé.").text()).contains("400.000", "Chưa ghi").doesNotContain("450.000 đ");
        var many = voice("Đi chợ mua rau 15 nghìn, thịt 80 nghìn, trứng 35 nghìn.");
        assertThat(many.text()).contains("15.000", "80.000", "35.000", "130.000", "Chưa ghi");
        assertThat(count("spending_entry")).isZero();
        assertThat(voice("Thằng Nam mới mua xe 50 triệu.").buttons()).isEmpty();
        assertThat(voice("Hôm nay đi bộ được 10 nghìn bước.").buttons()).isEmpty();
        assertThat(voice("Mai mua áo 300 nghìn.").buttons()).isEmpty();
    }

    @Test void remindersWaitForAnAnswer() {
        assertThat(voice("Đánh thức mình lúc sáu giờ sáng mai.").text()).contains("06:00", "xác nhận lịch");
        say("hủy");
        assertThat(voice("Nhắc mình mỗi tối 9 giờ uống thuốc.").text()).contains("uống thuốc", "mỗi ngày lúc 21:00", "Nhắn “ừ”");
        assertThat(count("reminder")).isZero();
        assertThat(say("ừ")).contains("Uống thuốc", "21:00");
        assertThat(count("reminder")).isOne();
        assertThat(voice("Chiều mai 3 giờ họp với anh Long.").text()).contains("15:00", "Nhắn “ừ”");
        assertThat(count("reminder")).isOne();
        assertThat(voice("Hủy lịch uống thuốc.").buttons()).isEmpty();
        assertThat(count("reminder")).isOne();
    }

    @Test void questionsAreAnsweredWithoutChangingAnything() {
        say("ăn trưa 50k");
        say("nhắc mình mai 8h họp");
        say("ghi: xe để ở hầm B2");
        assertThat(spokenQuestions.answerSpoken(message("/voice"), "Hôm nay chi bao nhiêu.")).isTrue();
        assertThat(tg.last(chat).text()).contains("50.000");
        assertThat(spokenQuestions.answerSpoken(message("/voice"), "Mai mình có việc gì?")).isTrue();
        assertThat(tg.last(chat).text()).contains("08:00", "Họp");
        assertThat(spokenQuestions.answerSpoken(message("/voice"), "Xe để ở đâu.")).isTrue();
        assertThat(tg.last(chat).text()).contains("hầm B2");
        for (var text : List.of("Xóa khoản ăn trưa đi được không", "Đồng ý", "Ăn sáng 35 nghìn", "Hủy lịch họp mai có được không", "Đổi mã PIN thế nào", "Tắt bản tin được không"))
            assertThat(spokenQuestions.answerSpoken(message("/voice"), text)).as(text).isFalse();
        assertThat(count("spending_entry")).isOne();
        assertThat(count("reminder")).isOne();
        assertThat(count("note")).isOne();
    }
}
