package vn.botnhacviec.usualentry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.insight.service.MoneyHabitService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Ghi khoản quen bằng một nút, và “ghi như hôm qua” không được đụng tới khoản vừa ghi. */
class UsualEntryFlowTest extends FlowTestBase {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 12);

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired MoneyHabitService habits;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        at(TODAY.minusDays(3), "09:00");
        chat = UUID.randomUUID().toString();
        say("/start");
    }

    private void at(LocalDate day, String time) {
        clock.set(LocalDateTime.parse(day + "T" + time).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
    }

    private String say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return last().text();
    }

    private OutgoingMessage last() {
        return telegram.last(chat);
    }

    private List<String> labels() {
        return last().buttons().stream().flatMap(List::stream).map(Button::label).toList();
    }

    private String tap(OutgoingMessage shown, String label) {
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().equals(label)).findFirst()
                .orElseThrow(() -> new AssertionError("không có nút “" + label + "” dưới: " + shown)).data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return last().text();
    }

    private long user() {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, chat);
    }

    private int count(LocalDate day) {
        return db.queryForObject("select count(*) from spending_entry where user_id=? and spent_on=?", Integer.class, user(), day);
    }

    /** Hôm kia hai khoản, hôm qua ba khoản, trong đó cà phê lặp lại. */
    private void twoDays() {
        at(TODAY.minusDays(2), "08:00");
        say("cà phê 25k");
        say("gửi xe 5k");
        at(TODAY.minusDays(1), "08:00");
        say("cà phê 25k");
        say("ăn trưa 45k");
        say("đổ xăng 80k");
        at(TODAY, "12:00");
    }

    @Test
    void repeatingYesterdayOffersItsEntriesAndRecordsOnlyWhatIsPressed() {
        twoDays();
        say("trà đá 10k");
        assertThat(say("ghi như hôm qua")).contains("Hôm qua bạn ghi 3 khoản", "ghi cho hôm nay");
        assertThat(labels()).containsExactly("cà phê 25k", "ăn trưa 45k", "đổ xăng 80k");
        assertThat(count(TODAY)).as("chưa bấm thì chưa ghi gì, và khoản vừa ghi vẫn ở hôm nay").isEqualTo(1);
        var shown = last();
        assertThat(tap(shown, "ăn trưa 45k")).contains("Đã ghi khoản chi", "ăn trưa", "45.000");
        assertThat(count(TODAY)).isEqualTo(2);
        assertThat(count(TODAY.minusDays(1))).isEqualTo(3);
        var rest = telegram.to(chat).stream().filter(m -> m.text().contains("Còn các khoản này của hôm qua")).toList().getLast();
        assertThat(rest.buttons().stream().flatMap(List::stream).map(Button::label)).containsExactly("cà phê 25k", "đổ xăng 80k");
        tap(rest, "cà phê 25k");
        tap(rest, "đổ xăng 80k");
        assertThat(count(TODAY)).isEqualTo(4);
        assertThat(say("hôm nay chi như hôm qua")).contains("đã ghi đủ các khoản như hôm qua");
    }

    @ParameterizedTest
    @ValueSource(strings = {"như hôm qua", "y như hôm qua nhé", "giống hôm qua", "lặp lại hôm qua", "ghi giống hôm qua", "hôm nay chi y hôm qua", "ghi lại các khoản hôm qua",
            "chép lại khoản hôm qua", "hôm nay ghi như hôm qua đi"})
    void comparingWithYesterdayNeverMovesTheEntryJustWritten(String said) {
        twoDays();
        say("trà đá 10k");
        assertThat(say(said)).contains("Hôm qua bạn ghi 3 khoản");
        assertThat(count(TODAY)).isEqualTo(1);
        assertThat(count(TODAY.minusDays(1))).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cái đó hôm qua", "ghi hôm qua", "ghi là hôm qua", "khoản đó là của hôm qua"})
    void correctingTheDayStillWorks(String said) {
        twoDays();
        say("trà đá 10k");
        String reply = say(said);
        if (reply.contains("đồng ý")) say("đồng ý");
        assertThat(count(TODAY)).as(said + " → " + reply).isZero();
        assertThat(count(TODAY.minusDays(1))).isEqualTo(4);
    }

    @Test
    void anEntryRepeatedThreeTimesGetsItsOwnButton() {
        twoDays();
        int before = telegram.to(chat).size();
        assertThat(say("cà phê 25k")).contains("Bạn hay ghi “cà phê 25k”", "tắt nút khoản quen");
        assertThat(telegram.to(chat).subList(before, telegram.to(chat).size())).as("lời đáp cho khoản, rồi tin báo có nút").hasSize(2);
        assertThat(last().buttons().getFirst()).containsExactly(new Button("cà phê 25k", "menu:say:cà phê 25k"));
        assertThat(labels()).contains("💸 Chi hôm nay");
        say("/menu");
        assertThat(labels().getFirst()).isEqualTo("cà phê 25k");
        at(TODAY.plusDays(1), "08:00");
        assertThat(say("cà phê 25k")).as("bấm nút là gửi đúng câu này, và không báo lại nút đã có").contains("Đã ghi khoản chi").doesNotContain("Bạn hay ghi");
        assertThat(count(TODAY.plusDays(1))).isEqualTo(1);
    }

    @Test
    void usualEntriesAreListedOnRequestAndTheButtonsCanBeTurnedOff() {
        assertThat(say("khoản quen")).contains("Chưa có khoản nào lặp đủ 3 lần");
        twoDays();
        say("cà phê 25k");
        assertThat(say("khoản hay ghi")).as("trước đây câu này bị hiểu là xóa khoản").contains("Hôm nay bạn đã ghi hết các khoản quen");
        at(TODAY.plusDays(1), "08:00");
        for (String said : List.of("khoản hay ghi", "các khoản mình hay mua", "ghi nhanh", "ghi như mọi khi", "hôm nay như mọi hôm"))
            assertThat(say(said)).as(said).contains("Các khoản bạn hay ghi");
        assertThat(labels()).containsExactly("cà phê 25k");
        assertThat(tap(last(), "cà phê 25k")).contains("Đã ghi khoản chi", "cà phê");
        assertThat(count(TODAY.plusDays(1))).isEqualTo(1);
        assertThat(say("tắt nút khoản quen")).contains("Đã bỏ nút khoản quen");
        assertThat(labels()).doesNotContain("cà phê 25k").contains("💸 Chi hôm nay");
        say("/menu");
        assertThat(labels()).doesNotContain("cà phê 25k");
        assertThat(say("bật nút khoản quen")).contains("Đã bật nút khoản quen");
        assertThat(labels()).contains("cà phê 25k");
    }

    private long announced(String text) {
        return telegram.to(chat).stream().filter(m -> m.text().contains("mình để sẵn nút") && m.text().contains(text)).count();
    }

    /** Bốn khoản quen tranh ba chỗ: khoản rời bàn phím rồi quay lại thì không báo thêm lần nữa. */
    @Test
    void aButtonThatComesBackIsAnnouncedOnlyOnce() {
        for (int ago = 9; ago >= 7; ago--) {
            at(TODAY.minusDays(ago), "08:00");
            List.of("cà phê 25k", "gửi xe 5k", "ăn trưa 45k").forEach(this::say);
        }
        for (int ago = 6; ago >= 3; ago--) {
            at(TODAY.minusDays(ago), "08:00");
            say("trà đá 10k");
        }
        say("/menu");
        assertThat(labels()).as("trà đá ghi nhiều hơn nên đẩy cà phê ra").contains("trà đá 10k").doesNotContain("cà phê 25k");
        at(TODAY.minusDays(1), "08:00");
        say("cà phê 25k");
        at(TODAY, "08:00");
        say("gửi xe 5k");
        say("/menu");
        assertThat(labels()).contains("cà phê 25k");
        assertThat(announced("cà phê 25k")).isEqualTo(1);
        assertThat(announced("trà đá 10k")).isEqualTo(1);
    }

    /** Chat đang khóa vẫn trả lời /start và /help, nhưng không được để lộ khoản chi trên bàn phím. */
    @Test
    void aLockedChatShowsNoEntriesOnTheKeyboard() {
        twoDays();
        say("cà phê 25k");
        assertThat(buttonsAfter("/start")).contains("cà phê 25k");
        db.update("update app_user set pin_hash='x' where id=?", user());
        db.update("update channel_account set unlocked_until=-1 where external_user_id=?", chat);
        for (String command : List.of("/start", "/help"))
            assertThat(buttonsAfter(command)).as(command).doesNotContain("cà phê 25k").contains("💸 Chi hôm nay");
    }

    /** Mọi nút trong các tin bot trả lời câu này, vì /start gửi hai tin. */
    private List<String> buttonsAfter(String text) {
        int before = telegram.to(chat).size();
        say(text);
        return telegram.to(chat).stream().skip(before).flatMap(m -> m.buttons().stream()).flatMap(List::stream).map(Button::label).toList();
    }

    @Test
    void theEveningReminderCarriesTheButtons() {
        twoDays();
        say("cà phê 25k");
        say("nhắc ghi chi tiêu");
        at(TODAY.plusDays(1), "21:05");
        habits.sendEvening();
        assertThat(last().text()).contains("Hôm nay bạn chưa ghi khoản nào", "Khoản hay ghi thì bấm nút");
        assertThat(labels()).containsExactly("cà phê 25k", "Hôm nay không chi", "Tắt nhắc");
        assertThat(tap(last(), "cà phê 25k")).contains("Đã ghi khoản chi", "13/11/2026");
        assertThat(count(TODAY.plusDays(1))).isEqualTo(1);
    }

    @Test
    void nothingToRepeatIsSaidPlainly() {
        at(TODAY, "12:00");
        assertThat(say("ghi như hôm qua")).contains("Hôm qua bạn chưa ghi khoản chi nào");
        assertThat(last().buttons()).isEmpty();
    }

    @Test
    void aButtonOfADeletedEntryRecordsNothing() {
        twoDays();
        say("ghi như hôm qua");
        var shown = last();
        db.update("delete from spending_entry where user_id=?", user());
        assertThat(tap(shown, "ăn trưa 45k")).contains("không còn trong sổ");
        assertThat(count(TODAY)).isZero();
    }
}
