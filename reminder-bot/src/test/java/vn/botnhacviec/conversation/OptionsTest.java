package vn.botnhacviec.conversation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Khi chưa rõ ý, bot đưa lựa chọn: bấm nút trên Telegram, nhắn số trên Zalo. */
class OptionsTest extends FlowTestBase {
    @Autowired JdbcTemplate db;
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter tg;
    @Autowired @Qualifier("fakeZalo") FakeChannelAdapter zalo;
    @Autowired MutableClock clock;
    private String chat;

    @BeforeEach void init() {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        chat = UUID.randomUUID().toString();
    }

    private OutgoingMessage say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return tg.last(chat);
    }
    private void press(String who, String data) { bot.handle(IncomingMessage.callback(Channel.TELEGRAM, who, who, "An", UUID.randomUUID().toString(), data, "1", "")); }
    private static String button(OutgoingMessage m, String label) {
        return m.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
    }
    private long count(String table, String user) {
        return db.queryForObject("select count(*) from " + table + " where user_id=(select user_id from channel_account where external_user_id=?)", Long.class, user);
    }

    @Test void unclearAmountOffersFourMeanings() {
        var asked = say("Nam 200k");
        assertThat(asked.text()).contains("tiền vào hay tiền ra", "Bấm chọn");
        assertThat(asked.buttons()).hasSize(4);
        String lend = button(asked, "Nam mượn mình");
        press(chat + "x", lend); // người khác bấm nút của mình thì không có tác dụng
        assertThat(count("debt_event", chat)).isZero();
        press(chat, lend);
        assertThat(tg.last(chat).text()).contains("Nam còn nợ bạn 200.000 đ");
        press(chat, lend); // bấm hai lần chỉ ghi một lần
        assertThat(count("debt_event", chat)).isOne();
        assertThat(count("spending_entry", chat)).isZero();
    }

    @Test void unclearSentenceOffersWhatToDo() {
        var asked = say("gia hạn thẻ thư viện");
        assertThat(asked.text()).contains("Bạn muốn làm gì với “gia hạn thẻ thư viện”");
        press(chat, button(asked, "Nhắc mình việc này"));
        var when = tg.last(chat);
        assertThat(when.text()).contains("lúc nào");
        press(chat, button(when, "Sáng mai"));
        assertThat(tg.last(chat).text()).contains("Gia hạn thẻ thư viện", "08:00", "17/12");
        assertThat(count("reminder", chat)).isOne();

        press(chat, button(say("tranh treo hành lang tầng hai"), "Lưu thành ghi chú"));
        assertThat(count("note", chat)).isOne();
    }

    @Test void choicesExpireAndDoNotLeakIntoTheNextTopic() {
        String old = button(say("Nam 200k"), "Chi 200k");
        clock.advance(Duration.ofMinutes(11));
        press(chat, old);
        assertThat(count("spending_entry", chat)).isZero();
        say("Hoa 300k");
        say("ăn trưa 50k");
        say("2");
        assertThat(count("spending_entry", chat)).isOne();
        // "thứ 2" là ngày trong tuần, không phải lựa chọn số 2
        say("Tú 400k");
        say("thứ 2");
        assertThat(count("spending_entry", chat)).isOne();
    }

    @Test void zaloUsersAnswerWithANumber() {
        bot.handle(IncomingMessage.text(Channel.ZALO, chat, chat, true, "An", "chào").withSourceId("z0" + chat));
        bot.handle(IncomingMessage.text(Channel.ZALO, chat, chat, true, "An", "Nam 200k").withSourceId("z1" + chat));
        assertThat(zalo.last(chat).text()).contains("1 = 💸 Chi 200k Nam", "3 = Nam mượn mình 200k");
        bot.handle(IncomingMessage.text(Channel.ZALO, chat, chat, true, "An", "1").withSourceId("z2" + chat));
        assertThat(zalo.last(chat).text()).contains("Đã ghi khoản chi", "200.000 đ");
        assertThat(count("spending_entry", chat)).isOne();
    }

    @Test void aSensitiveSentenceIsNotRepeatedOnButtons() {
        var reply = say("stk 0123456789012 của mẹ nhé bot ơi");
        assertThat(reply.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::label)).noneMatch(l -> l.contains("0123456789012"));
    }
}
