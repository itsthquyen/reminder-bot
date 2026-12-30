package vn.botnhacviec.expense;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.insight.service.MoneyHabitService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Nút dưới khoản vừa ghi, sửa tin đã gửi, nhiều khoản một tin và nhắc ghi sổ cuối ngày. */
class EntryQuickActionTest extends FlowTestBase {

    private static final Instant NOON = Instant.parse("2026-11-04T05:00:00Z");

    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired MoneyHabitService habits;
    @Autowired JdbcTemplate db;
    String chat;

    @BeforeEach
    void setup() {
        chat = UUID.randomUUID().toString();
        clock.set(NOON);
    }

    private IncomingMessage typed(String text, long id) {
        return IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Lan", text).withSourceId(chat + ":" + id).referring(id, null);
    }

    private String say(String text, long id) {
        conversation.handle(typed(text, id));
        return tg.last(chat).text();
    }

    private String edit(String text, long id) {
        conversation.handle(typed(text, id).withEvent(IncomingMessage.Event.EDITED));
        return tg.last(chat).text();
    }

    private String button(String label) {
        return tg.last(chat).buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
    }

    private String press(String data) {
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", UUID.randomUUID().toString(), data, "1", "tin cũ"));
        return tg.last(chat).text();
    }

    private String tap(String label) {
        return press(button(label));
    }

    private long user() {
        return db.queryForObject("select user_id from channel_account where external_chat_id=?", Long.class, chat);
    }

    private List<Long> amounts() {
        return db.queryForList("select amount from spending_entry where user_id=? order by id", Long.class, user());
    }

    @Test
    void changesCategoryAndRemembersIt() {
        say("cà phê 30k", 1);
        tap("Đổi nhóm");
        assertThat(tap("Mua sắm")).contains("sang nhóm Mua sắm", "Lần sau “cà phê”");
        assertThat(say("cà phê 25k", 2)).contains("Mua sắm");
    }

    @Test
    void undoRemovesOnlyThatEntryAndOnlyOnce() {
        say("phở 45k", 1);
        String undo = button("Hoàn tác");
        say("grab 60k", 2);
        assertThat(press(undo)).contains("Đã bỏ khoản phở");
        assertThat(press(undo)).contains("Mình chưa đổi gì");
        assertThat(amounts()).containsExactly(60_000L);
    }

    @Test
    void oldButtonsDoNothingAfterTheEntryChanged() {
        say("phở 45k", 1);
        String undo = button("Hoàn tác");
        edit("phở 50k", 1);
        assertThat(press(undo)).contains("Mình chưa đổi gì");
        assertThat(amounts()).containsExactly(50_000L);
    }

    @Test
    void anotherPersonCannotUseTheButtons() {
        say("phở 45k", 1);
        String undo = button("Hoàn tác"), owner = chat;
        chat = UUID.randomUUID().toString();
        say("bún 40k", 1);
        assertThat(press(undo)).contains("Mình chưa đổi gì");
        chat = owner;
        assertThat(amounts()).containsExactly(45_000L);
    }

    @Test
    void editingTheMessageEditsTheEntry() {
        say("cà phê 30k", 7);
        assertThat(edit("cà phê 35k", 7)).contains("đã sửa khoản", "30.000 đ", "35.000 đ");
        assertThat(edit("trà sữa 40k", 7)).contains("cà phê · 35.000 đ", "trà sữa · 40.000 đ");
        assertThat(amounts()).containsExactly(40_000L);
        assertThat(edit("hôm qua trà sữa 40k", 7)).contains("ngày 03/11/2026");
    }

    @Test
    void editThatIsNotOneClearAmountChangesNothing() {
        say("cà phê 30k", 7);
        assertThat(edit("cà phê 30k, bánh 20k", 7)).contains("chưa đọc được", "30.000 đ");
        assertThat(edit("được thưởng 30k", 7)).contains("chưa đọc được");
        assertThat(amounts()).containsExactly(30_000L);
    }

    @Test
    void editWithoutChangeOrWithoutMoneyStaysSilent() {
        say("cà phê 30k", 7);
        int before = tg.to(chat).size();
        edit("Cà phê 30k", 7);
        edit("chào nhé", 99);
        assertThat(tg.to(chat)).hasSize(before);
        assertThat(edit("bún 40k", 99)).contains("chưa đổi gì");
        assertThat(amounts()).containsExactly(30_000L);
    }

    @Test
    void multipleEntriesInOneMessageAddUp() {
        String[] names = {"ăn sáng", "cafe", "gửi xe", "phở", "grab", "đi chợ", "xăng", "bánh mì", "trà sữa", "cắt tóc", "thuốc cảm", "vé xem phim"};
        String[] joins = {", ", " và ", "\n", "; ", ",", " rồi "};
        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            clock.set(NOON.plusSeconds(i * 60L));
            int count = 2 + i % 4;
            long total = 0;
            var text = new StringBuilder();
            for (int k = 0; k < count; k++) {
                long thousands = 5 + (i * 7L + k * 13L) % 180;
                total += thousands * 1000;
                String price = switch ((i + k) % 3) {
                    case 0 -> thousands + "k";
                    case 1 -> thousands + ".000đ";
                    default -> thousands + " nghìn";
                };
                String name = names[(i * 5 + k * 3) % names.length];
                text.append(k == 0 ? "" : joins[i % joins.length]).append(i % 5 == 4 ? price + " " + name : name + " " + price);
            }
            String reply = say(text.toString(), 1000 + i);
            if (!reply.contains("Tổng chi " + String.format("%,d", total).replace(',', '.') + " đ")) wrong.add(text + " → " + reply.lines().findFirst().orElse(""));
        }
        assertThat(wrong).as("câu nhiều khoản đọc sai tổng").isEmpty();
    }

    @Test
    void remindsInTheEveningOnlyWhenNothingWasLoggedThenStops() {
        say("nhắc tôi ghi chi tiêu mỗi tối 21h nếu chưa ghi", 1);
        assertThat(tg.last(chat).text()).contains("21:00");
        say("cà phê 30k", 2);
        assertThat(evening(0)).isZero();
        for (int day = 1; day <= 3; day++) {
            assertThat(evening(day)).as("ngày " + day).isEqualTo(1);
            assertThat(evening(day)).as("không nhắc hai lần").isZero();
        }
        assertThat(tg.last(chat).text()).contains("từ mai mình thôi nhắc");
        assertThat(evening(4)).isZero();
    }

    /** 21:05 giờ Việt Nam của ngày thứ day. */
    private int evening(int day) {
        clock.set(Instant.parse("2026-11-04T14:05:00Z").plus(Duration.ofDays(day)));
        int before = tg.to(chat).size();
        habits.sendEvening();
        return tg.to(chat).size() - before;
    }

    @Test
    void invitesOnceAfterAWeekOfLogging() {
        for (int day = 0; day < 9; day++) {
            clock.set(NOON.plus(Duration.ofDays(day)));
            say("cà phê " + (20 + day) + "k", day + 1);
        }
        List<OutgoingMessage> invites = tg.to(chat).stream().filter(m -> m.text().contains("Mình chỉ hỏi một lần")).toList();
        assertThat(invites).hasSize(1);
        press(invites.getFirst().buttons().getFirst().getFirst().data());
        assertThat(db.queryForObject("select evening_on from money_habit where user_id=?", Boolean.class, user())).isTrue();
        assertThat(db.queryForObject("select weekly_day from budget_alert_setting where user_id=?", Integer.class, user())).isEqualTo(7);
    }
}
