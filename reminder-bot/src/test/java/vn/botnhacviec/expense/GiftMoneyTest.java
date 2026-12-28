package vn.botnhacviec.expense;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Những câu từng bị ghi ngược chiều tiền hoặc ghi nhầm số, tìm được ngày 23/12/2026. */
class GiftMoneyTest extends FlowTestBase {

    @Autowired private JdbcTemplate db;
    @Autowired private ConversationService bot;
    @Autowired private FakeChannelAdapter telegram;
    @Autowired private MutableClock clock;
    private String chat;

    @BeforeEach
    void newPerson() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        chat = UUID.randomUUID().toString();
        say("chào");
    }

    private String say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(chat).text();
    }

    private Map<String, Object> entry() {
        return db.queryForMap("select amount,is_income from spending_entry where user_id=(select user_id from channel_account where external_user_id=?)", chat);
    }

    private long entries() {
        return db.queryForObject("select count(*) from spending_entry where user_id=(select user_id from channel_account where external_user_id=?)", Long.class, chat);
    }

    @ParameterizedTest
    @CsvSource({
            "lì xì cháu Bi 100k, 100000", "mừng tuổi bà ngoại 500k, 500000", "mừng cưới Lan 500k, 500000", "phúng viếng bác Ba 300k, 300000",
            "hôm qua lì xì con chị Hoa 200k, 200000", "mình lì xì tụi nhỏ 300k, 300000", "đi viếng bà cụ hàng xóm 200k, 200000"})
    void givingIsSpending(String text, long amount) {
        say(text);
        assertThat(entry()).containsEntry("AMOUNT", amount).containsEntry("IS_INCOME", false);
    }

    @ParameterizedTest
    @CsvSource({
            "Lan mừng cưới mình 1 triệu, 1000000", "được bà lì xì 200k, 200000", "cô Tư lì xì cho con mình 100k, 100000", "bác Hai mừng tuổi mình 500k, 500000",
            "anh Tuấn mừng cưới vợ chồng mình 2 triệu, 2000000", "bà ngoại lì xì cho cháu 200k, 200000"})
    void receivingIsIncome(String text, long amount) {
        say(text);
        assertThat(entry()).containsEntry("AMOUNT", amount).containsEntry("IS_INCOME", true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"chia lương 12tr: 50% thiết yếu, 30% cá nhân, 20% tiết kiệm", "lì xì 5 cháu mỗi đứa 50k", "phân bổ thu nhập 20tr 60% chi tiêu 40% tiết kiệm"})
    void unclearSumsAreNotWritten(String text) {
        say(text);
        assertThat(entries()).isZero();
    }

    @Test
    void asksWhatPeopleGaveMe() {
        say("mừng cưới Lan 500k");
        say("Lan mừng cưới mình 1 triệu");
        assertThat(say("Lan mừng cưới mình bao nhiêu")).contains("1.000.000").doesNotContain("500.000");
    }

    @Test
    void aPastedBankAlertIsWrittenOnlyAfterYes() {
        assertThat(say("TK 0123 GD: -50,000VND 16/12 09:15 SD 1,200,000VND ND: TT CA PHE")).contains("50.000").doesNotContain("1.200.000");
        assertThat(entries()).isZero();
        assertThat(say("ghi đi")).contains("50.000");
        assertThat(entry()).containsEntry("AMOUNT", 50_000L).containsEntry("IS_INCOME", false);
    }

    @Test
    void aPastedBankAlertCanBeSkipped() {
        say("BIDV 16/12/2026 09:15 TK 123xxx +2,000,000VND; So du:3,200,000VND; ND: LAN CHUYEN TIEN");
        say("bỏ qua");
        assertThat(entries()).isZero();
    }
}
