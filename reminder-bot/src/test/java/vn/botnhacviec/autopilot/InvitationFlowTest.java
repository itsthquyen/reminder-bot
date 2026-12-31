package vn.botnhacviec.autopilot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Người mới được mời bật phần tự động đúng một lần, ngay sau việc đầu tiên họ làm được. */
@TestPropertySource(properties = {"app.autopilot.invite=true", "APP_ADMIN_TELEGRAM_IDS=chu-bot"})
class InvitationFlowTest extends FlowTestBase {

    private static final String ASKED = "Mình còn tự làm được mấy việc này";

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        clock.set(Instant.parse("2026-11-12T05:00:00Z"));
        chat = UUID.randomUUID().toString();
    }

    private List<OutgoingMessage> say(String text) {
        int before = telegram.to(chat).size();
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        var all = telegram.to(chat);
        return List.copyOf(all.subList(before, all.size()));
    }

    private String tap(OutgoingMessage shown, String label) {
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return telegram.last(chat).text();
    }

    private int on(String table, String condition) {
        return db.queryForObject("select count(*) from " + table + " where user_id=(select user_id from channel_account where external_user_id=?) and " + condition,
                Integer.class, chat);
    }

    @Test
    void theFirstEntryBringsOneInvitationThatTurnsEverythingOn() {
        assertThat(say("/start")).extracting(OutgoingMessage::text).noneMatch(t -> t.contains(ASKED)).first().asString().contains("nhắn “tự động”");
        var replies = say("ăn trưa 50k");
        assertThat(replies).hasSize(2);
        assertThat(replies.getFirst().text()).contains("Đã ghi khoản chi");
        assertThat(replies.getLast().text()).contains(ASKED, "• Tin nóng", "• Tổng kết tuần", "• Tổng kết tháng", "• Nhắc ghi chi tiêu", "chỉ hỏi một lần")
                .as("tự ghi vào sổ là chuyện khác, phải tự bật").doesNotContain("Tự ghi từ ngân hàng");
        assertThat(tap(replies.getLast(), "Bật hết")).contains("Đã bật tự động", "✅ Tin nóng", "✅ Tổng kết tháng");
        assertThat(on("news_reader", "enabled=true")).isEqualTo(2);
        assertThat(on("money_habit", "evening_on=true")).isEqualTo(1);
        assertThat(say("cà phê 25k")).hasSize(1);
    }

    @Test
    void theFirstReminderInvitesTooAndNoMeansNo() {
        say("/start");
        var replies = say("nhắc tôi 5h chiều nay họp nhóm");
        assertThat(replies).hasSize(2);
        assertThat(replies.getFirst().text()).contains("Họp nhóm");
        assertThat(tap(replies.getLast(), "Không cần")).contains("mình không hỏi lại");
        assertThat(say("ăn trưa 50k")).hasSize(1);
        assertThat(on("news_reader", "enabled=true")).isZero();
    }

    @Test
    void onlyWhatIsStillOffIsOffered() {
        say("bật tin hot");
        var invite = say("ăn trưa 50k").getLast();
        assertThat(invite.text()).contains(ASKED, "• Tổng kết tuần").doesNotContain("• Tin nóng");
        assertThat(tap(invite, "Chọn từng mục")).contains("Những việc mình tự làm", "✅ Tin nóng", "▫️ Tổng kết tuần");
    }

    @Test
    void whoeverTurnedEverythingOnIsNotAsked() {
        say("bật tự động");
        assertThat(say("ăn trưa 50k")).hasSize(1);
    }

    @Test
    void aNewPersonWhoSkipsStartGetsAShortWelcome() {
        var replies = say("ăn trưa 50k");
        assertThat(replies.getFirst().text().lines().count()).as("trước đây là bản hướng dẫn 56 dòng").isLessThan(8);
        assertThat(replies).anySatisfy(m -> assertThat(m.text()).contains("Đã ghi khoản chi"));
    }
}
