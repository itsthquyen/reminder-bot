package vn.botnhacviec.feedback;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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

/** Góp ý và báo lỗi tới được người làm bot, và không bị hiểu thành một lệnh khác. */
@TestPropertySource(properties = {"app.autopilot.invite=true", "APP_ADMIN_TELEGRAM_IDS=chu-bot"})
class OwnerNoteFlowTest extends FlowTestBase {

    private static final String OWNER = "chu-bot";

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        clock.set(Instant.parse("2026-11-12T05:00:00Z"));
        db.update("delete from owner_note");
        chat = UUID.randomUUID().toString();
        say(OWNER, "/start");
        say(chat, "/start");
        say(chat, "bật tự động");
    }

    private String say(String who, String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, who, who, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(who).text();
    }

    private List<String> toOwner(Runnable work) {
        int before = telegram.to(OWNER).size();
        work.run();
        var all = telegram.to(OWNER);
        return all.subList(before, all.size()).stream().map(OutgoingMessage::text).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "góp ý: nút hoàn tác khó thấy quá | góp ý | nút hoàn tác khó thấy quá",
            "Góp ý: cho thêm giá vàng, giá bạc | góp ý | cho thêm giá vàng, giá bạc",
            "góp ý cho bot là chữ hơi nhỏ | góp ý | chữ hơi nhỏ",
            "báo lỗi: ghi sai nhóm khoản xăng | báo lỗi | ghi sai nhóm khoản xăng",
            "mình muốn góp ý chút: ăn trưa 50k mà ghi thành ăn tối | góp ý | ăn trưa 50k mà ghi thành ăn tối",
            "nhắn chủ bot là tin AI hơi nhiều | góp ý | tin AI hơi nhiều"})
    void whateverFollowsIsPassedOnInsteadOfBeingDone(String said, String kind, String note) {
        say(chat, "trà đá 5k");
        var got = toOwner(() -> assertThat(say(chat, said)).contains("Đã chuyển " + kind, note));
        assertThat(got).singleElement().asString().contains(kind, note);
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=(select user_id from channel_account where external_user_id=?)", Integer.class, chat))
                .as("nhắc tới tiền trong lời góp ý không phải là ghi khoản").isEqualTo(1);
    }

    @Test
    void namesAndNumbersAreHiddenBeforeAnyoneElseSeesThem() {
        var got = toOwner(() -> assertThat(say(chat, "góp ý: bot nhắn cho chị Hoa số 0912345678 bị lỗi trên Zalo")).contains("đã được che"));
        assertThat(got).singleElement().asString().contains("[tên]", "[số]", "Zalo").doesNotContain("Hoa", "0912345678");
        assertThat(db.queryForObject("select text_enc from owner_note", String.class)).doesNotContain("Zalo");
    }

    @Test
    void sayingOnlyFeedbackAsksWhatItIs() {
        assertThat(say(chat, "góp ý")).contains("Bạn muốn góp ý điều gì");
        assertThat(toOwner(() -> assertThat(say(chat, "bản tin sáng nên ngắn hơn")).contains("Đã chuyển góp ý"))).hasSize(1);
        assertThat(say(chat, "báo lỗi")).contains("báo lỗi điều gì");
        assertThat(say(chat, "thôi khỏi")).contains("lúc nào cần");
        assertThat(toOwner(() -> assertThat(say(chat, "ăn trưa 50k")).contains("Đã ghi khoản chi"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"góp ý: mật khẩu wifi là 12345678", "góp ý: ạ"})
    void secretsAndEmptyNotesAreNotPassedOn(String said) {
        assertThat(toOwner(() -> say(chat, said))).isEmpty();
        assertThat(db.queryForObject("select count(*) from owner_note", Integer.class)).isZero();
    }

    @Test
    void fiveADayIsEnoughAndOnlyTheOwnerReadsThem() {
        for (int i = 1; i <= 5; i++) assertThat(say(chat, "góp ý: ý thứ " + i + " của mình")).contains("Đã chuyển");
        assertThat(say(chat, "góp ý: thêm ý nữa")).contains("đủ 5 lời nhắn");
        assertThat(say(OWNER, "xem góp ý")).contains("Các lời nhắn gần đây", "ý thứ 5", "ý thứ 1");
        assertThat(say(chat, "xem góp ý")).doesNotContain("Các lời nhắn gần đây");
        assertThat(toOwner(() -> say(OWNER, "góp ý: nhớ làm trang cài điện thoại"))).as("chủ bot tự ghi thì không cần chuyển cho chính mình")
                .singleElement().asString().contains("Đã ghi lại góp ý của bạn");
    }
}
