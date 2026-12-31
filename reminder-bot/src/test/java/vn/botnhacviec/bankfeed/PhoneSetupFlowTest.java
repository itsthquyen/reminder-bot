package vn.botnhacviec.bankfeed;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.botnhacviec.bankfeed.service.PhoneInbox;
import vn.botnhacviec.bankfeed.service.PhoneSetupService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Cài điện thoại: bot gửi tệp macro điền sẵn địa chỉ, và trang web thấy tin đã tới chưa. */
class PhoneSetupFlowTest extends FlowTestBase {

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired PhoneSetupService setup;
    @Autowired PhoneInbox inbox;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        clock.set(Instant.parse("2026-12-30T05:00:00Z"));
        chat = UUID.randomUUID().toString();
        say(chat, "chào");
    }

    @AfterEach
    void filesAgain() {
        telegram.takesFiles = true;
    }

    private String say(String who, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, who, who, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(who).text();
    }

    private OutgoingMessage tap(String label) {
        var shown = telegram.last(chat);
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return telegram.last(chat);
    }

    private long user(String who) {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, who);
    }

    private static List<String> labels(OutgoingMessage message) {
        return message.buttons().stream().flatMap(List::stream).map(Button::label).toList();
    }

    @Test
    void androidGetsAFileThatWorksAsItIs() {
        say(chat, "nối điện thoại");
        var guide = tap("Android");
        assertThat(guide.text()).contains("Bấm vào tệp bot-tin-ngan-hang.macro", "18 ngân hàng").doesNotContain("/webhook/");
        assertThat(labels(guide)).contains("📱 Cài từng bước", "✅ Bật tự ghi");
        var file = telegram.filesTo(chat).getFirst();
        assertThat(file.name()).isEqualTo("bot-tin-ngan-hang.macro");
        JsonNode macro = JsonMapper.builder().build().readTree(file.data()).get("macro");
        JsonNode trigger = macro.get("m_triggerList").get(0), request = macro.get("m_actionList").get(0).get("requestConfig");
        assertThat(trigger.get("m_classType").asString()).isEqualTo("NotificationTrigger");
        assertThat(trigger.get("m_packageNameList").size()).isEqualTo(18).isEqualTo(trigger.get("m_applicationNameList").size());
        assertThat(request.get("requestType").asInt()).as("1 là POST").isEqualTo(1);
        String address = request.get("urlToOpen").asString();
        assertThat(address).startsWith("https://bot.example.com/webhook/dien-thoai/");
        assertThat(macro.get("m_GUID").asLong()).isNotZero().isNotEqualTo(trigger.get("m_SIGUID").asLong());

        // Đúng thứ mà MacroDroid sẽ gửi: các chỗ điền được thay bằng thông báo thật
        String body = request.get("contentBodyText").asString().replace("{not_app_name}", "VCB Digibank").replace("{not_title}", "Thông báo VCB")
                .replace("{notification}", "Bạn có thông báo mới").replace("{not_text_big}", "Số dư TK VCB 0123456789 -52,000 VND lúc 30-12-2026 12:31:10. Số dư 1,948,000 VND. Ref GRAB");
        String token = address.substring(address.lastIndexOf('/') + 1);
        assertThat(setup.status(user(chat)).lastAt()).isNull();
        assertThat(inbox.receive(token, "text/plain", body.getBytes(StandardCharsets.UTF_8))).isEqualTo(PhoneInbox.Outcome.ACCEPTED);
        assertThat(telegram.to(chat)).extracting(OutgoingMessage::text).anyMatch(t -> t.contains("Đã nối được với điện thoại")).anyMatch(t -> t.contains("52.000"));
        assertThat(setup.status(user(chat)).lastAt()).isEqualTo(clock.instant().getEpochSecond());
    }

    @Test
    void whenTheFileCannotBeSentTheStepsAreShownInstead() {
        telegram.takesFiles = false;
        say(chat, "nối điện thoại");
        var guide = tap("Android");
        assertThat(guide.text()).contains("Trigger", "/webhook/dien-thoai/", "chỉ hiện một lần");
        assertThat(labels(guide)).contains("📋 Chép địa chỉ", "📱 Cài từng bước");
    }

    @Test
    void iphoneStillGetsTheStepsWithTheAddress() {
        say(chat, "nối điện thoại");
        var guide = tap("iPhone");
        assertThat(guide.text()).contains("Phím tắt", "/webhook/dien-thoai/");
        assertThat(telegram.filesTo(chat)).isEmpty();
    }

    @Test
    void theWebPageFollowsTheSetupAndOnlyServesTheOwnersAddress() {
        long me = user(chat);
        assertThat(setup.status(me)).satisfies(s -> {
            assertThat(s.available()).isTrue();
            assertThat(s.made()).isFalse();
            assertThat(s.auto()).isFalse();
        });
        String address = setup.newAddress(me);
        assertThat(setup.status(me).made()).isTrue();
        assertThat(setup.sendMacro(me, address)).isTrue();
        String stranger = UUID.randomUUID().toString();
        say(stranger, "chào");
        assertThat(setup.sendMacro(user(stranger), address)).as("địa chỉ của người khác").isFalse();
        assertThat(setup.sendMacro(me, "https://ke-gian.example/webhook/dien-thoai/abc")).as("địa chỉ không phải do bot tạo").isFalse();
        assertThat(telegram.filesTo(stranger)).isEmpty();
        String fake = "https://ke-gian.example" + address.substring(address.indexOf("/webhook"));
        setup.sendMacro(me, fake);
        assertThat(new String(telegram.filesTo(chat).getLast().data(), StandardCharsets.UTF_8)).as("tên miền luôn là của bot").doesNotContain("ke-gian").contains("bot.example.com");
        setup.turnAuto(me, true);
        assertThat(setup.status(me).auto()).isTrue();
        assertThat(setup.newAddress(me)).as("tạo lại thì địa chỉ cũ chưa dùng tới bị bỏ").isNotEqualTo(address);
        assertThat(inbox.receive(address.substring(address.lastIndexOf('/') + 1), "text/plain", new byte[0])).isEqualTo(PhoneInbox.Outcome.REFUSED);
    }
}
