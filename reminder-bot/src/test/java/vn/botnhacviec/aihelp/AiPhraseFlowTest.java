package vn.botnhacviec.aihelp;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FakeClaude;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Câu lạ: xin phép trước khi gửi, AI đoán, người dùng xác nhận một lần rồi bot nhớ. AI không được đọc ghi chú, như cài đặt mặc định. */
@TestPropertySource(properties = "app.ai.notes=false")
class AiPhraseFlowTest extends FlowTestBase {

    private static final String ODD = "con Hoa hốt của tui 200 cành chưa chịu nhả";

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired FakeClaude claude;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        claude.reset();
        claude.enabled = true;
        claude.worker = t -> t.text().contains("[TEN1]") ? "[TEN1] nợ mình 200k" : "KHONG";
        clock.set(Instant.parse("2026-11-12T05:00:00Z"));
        chat = UUID.randomUUID().toString();
        say("/start");
    }

    @AfterEach
    void aiOffAgain() {
        claude.reset();
    }

    private OutgoingMessage say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat);
    }

    private OutgoingMessage tap(OutgoingMessage shown, String label) {
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst()
                .orElseThrow(() -> new AssertionError("không có nút “" + label + "” dưới: " + shown)).data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return telegram.last(chat);
    }

    private static List<String> labels(OutgoingMessage message) {
        return message.buttons().stream().flatMap(List::stream).map(Button::label).toList();
    }

    private List<Long> debts() {
        return db.queryForList("select amount from personal_debt where user_id=(select user_id from channel_account where external_user_id=?) and receivable=true order by amount",
                Long.class, chat);
    }

    @Test
    void nothingIsSentBeforeThePersonAgrees() {
        var unclear = say(ODD);
        assertThat(labels(unclear).getFirst()).isEqualTo("🤖 Nhờ AI đoán giúp");
        var explained = tap(unclear, "Nhờ AI");
        assertThat(explained.text()).contains("Anthropic", "sau khi che tên người");
        assertThat(claude.tasks).as("mới chỉ hỏi ý kiến").isEmpty();
        assertThat(tap(explained, "Thôi").text()).contains("không gửi gì đi");
        assertThat(labels(say("con Hoa hốt của tui 300 cành chưa chịu nhả"))).as("đã nói không thì không mời nữa").doesNotContain("🤖 Nhờ AI đoán giúp");
        assertThat(claude.tasks).isEmpty();
    }

    @Test
    void oneConfirmationIsRememberedForOtherNamesAndAmounts() {
        var proposal = tap(tap(say(ODD), "Nhờ AI"), "Đồng ý");
        assertThat(proposal.text()).contains("Có phải bạn muốn: Hoa nợ mình 200k?");
        assertThat(claude.tasks).hasSize(1);
        assertThat(claude.tasks.getFirst().text()).contains("[TEN1]", "200 cành").doesNotContain("Hoa");
        assertThat(debts()).as("chưa đồng ý thì chưa ghi").isEmpty();
        int before = telegram.to(chat).size();
        tap(proposal, "Đúng");
        assertThat(telegram.to(chat).subList(before, telegram.to(chat).size())).extracting(OutgoingMessage::text).first().asString().contains("Nhớ rồi", "/dahoc");
        assertThat(debts()).containsExactly(200_000L);

        say("con Nam hốt của tui 350 cành chưa chịu nhả");
        assertThat(claude.tasks).as("câu cùng kiểu thì không hỏi AI nữa").hasSize(1);
        assertThat(debts()).containsExactly(200_000L, 350_000L);
        claude.enabled = false;
        say("con Bình hốt của tui 90 cành chưa chịu nhả");
        assertThat(debts()).as("AI tắt vẫn hiểu câu đã học").containsExactly(90_000L, 200_000L, 350_000L);

        assertThat(say("/dahoc").text()).contains("🤖 con [ten1] hot cua tui {1} canh chua chiu nha", "[TEN1] nợ mình {1}k");
    }

    @Test
    void aWrongGuessIsDroppedAndNotRemembered() {
        say("bật AI");
        var proposal = say(ODD);
        assertThat(proposal.text()).contains("Có phải bạn muốn");
        assertThat(tap(proposal, "Không").text()).contains("mình không ghi gì");
        assertThat(debts()).isEmpty();
        assertThat(say("/dahoc").text()).doesNotContain("🤖 ");
        say(ODD);
        assertThat(claude.tasks).hasSize(2);
    }

    @Test
    void whenTheAiHasNoIdeaThePersonIsTold() {
        claude.worker = t -> "KHONG";
        assertThat(tap(tap(say(ODD), "Nhờ AI"), "Đồng ý").text()).contains("AI cũng chưa đoán ra");
        assertThat(say("con Hoa hốt của tui 400 cành chưa chịu nhả").text()).as("về cách trả lời cũ").contains("Bạn muốn làm gì");
    }

    @Test
    void secretsAreNeverOfferedAndOldButtonsExpire() {
        assertThat(labels(say("mật khẩu wifi nhà tui là abc12345 đó nha"))).doesNotContain("🤖 Nhờ AI đoán giúp");
        var unclear = say(ODD);
        clock.advance(Duration.ofMinutes(16));
        assertThat(tap(unclear, "Nhờ AI").text()).contains("đã hết hạn");
        assertThat(claude.tasks).isEmpty();
    }

    @Test
    void withoutAiNothingChanges() {
        claude.enabled = false;
        assertThat(labels(say(ODD))).doesNotContain("🤖 Nhờ AI đoán giúp").contains("🎓 Dạy câu này");
    }
}
