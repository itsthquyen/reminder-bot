package vn.botnhacviec.reminder;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Hoãn linh hoạt, lặp từ lúc làm xong, luân phiên, gộp tin và hỏi lại khi bị bỏ qua. */
class ReminderCareTest extends FlowTestBase {

    /** 08:00 giờ Việt Nam, thứ Hai 02/11/2026. */
    private static final Instant MORNING = Instant.parse("2026-11-02T01:00:00Z");

    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired ReminderDispatchJob dispatch;
    @Autowired JdbcTemplate db;
    String chat;

    @BeforeEach
    void setup() {
        db.update("update reminder set status='CANCELLED' where status in ('PENDING','SENDING')");
        chat = UUID.randomUUID().toString();
        tg.clearFailures();
        clock.set(MORNING);
    }

    private String say(String text) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Lan", text));
        return tg.last(chat).text();
    }

    private List<OutgoingMessage> tickAt(Instant at) {
        clock.set(at);
        int before = tg.to(chat).size();
        dispatch.tick();
        var all = tg.to(chat);
        return all.subList(before, all.size());
    }

    private void tap(OutgoingMessage message, String label) {
        String data = message.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst().orElseThrow().data();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", UUID.randomUUID().toString(), data, "1", message.text()));
    }

    private Instant nextFire() {
        return db.queryForObject("select min(fire_at) from reminder r join channel_account a on a.user_id=r.user_id where a.external_chat_id=? and r.status='PENDING'",
                java.time.OffsetDateTime.class, chat).toInstant();
    }

    @Test
    void snoozesToTonightAndTomorrowMorning() {
        say("nhắc tôi 9h gọi thợ");
        var due = tickAt(MORNING.plus(Duration.ofHours(1))).getFirst();
        tap(due, "Tối nay");
        assertThat(nextFire()).isEqualTo(Instant.parse("2026-11-02T13:00:00Z"));
        due = tickAt(Instant.parse("2026-11-02T13:00:05Z")).getFirst();
        assertThat(due.buttons().toString()).doesNotContain("Tối nay");
        tap(due, "Sáng mai");
        assertThat(nextFire()).isEqualTo(Instant.parse("2026-11-03T01:00:00Z"));
    }

    @Test
    void favouriteSnoozeComesFirst() {
        say("nhắc tôi 9h gọi thợ");
        var due = tickAt(MORNING.plus(Duration.ofHours(1))).getFirst();
        assertThat(due.buttons().getFirst().get(1).label()).contains("+15 phút");
        tap(due, "+1 giờ");
        due = tickAt(MORNING.plus(Duration.ofHours(2))).getFirst();
        assertThat(due.buttons().getFirst().get(1).label()).contains("+1 giờ");
    }

    @Test
    void repeatsFromTheDayItWasDone() {
        assertThat(say("thay lõi lọc nước, 3 tháng sau khi làm xong nhắc lại")).contains("Thay lõi lọc nước", "02/02/2027", "3 tháng");
        var due = tickAt(Instant.parse("2027-02-02T01:00:05Z")).getFirst();
        // Mười ngày sau mới làm: lần tới tính từ ngày làm
        clock.set(Instant.parse("2027-02-12T09:00:00Z"));
        tap(due, "Xong");
        assertThat(nextFire()).isEqualTo(Instant.parse("2027-05-12T01:00:00Z"));
        clock.set(Instant.parse("2027-02-20T09:00:00Z"));
        tap(due, "Xong");
        assertThat(nextFire()).as("bấm Xong lần nữa trên tin cũ không dời lịch").isEqualTo(Instant.parse("2027-05-12T01:00:00Z"));
    }

    @Test
    void understandsOtherWaysToSayIt() {
        assertThat(say("nhắc tôi 6 tháng sau khi thay dầu xe xong")).contains("Thay dầu xe", "02/05/2027");
        assertThat(say("cạo vôi răng 6 tháng một lần tính từ lúc làm xong")).contains("Cạo vôi răng", "02/05/2027");
    }

    @Test
    void turnsMoveOnlyWhenDone() {
        assertThat(say("luân phiên rửa bát: mẹ, Nam mỗi ngày 20h")).contains("Rửa bát", "mẹ → Nam");
        var first = tickAt(Instant.parse("2026-11-02T13:00:05Z")).getFirst();
        assertThat(first.text()).contains("Tới lượt: mẹ");
        var second = tickAt(Instant.parse("2026-11-03T13:00:05Z")).getFirst();
        assertThat(second.text()).as("chưa bấm Xong thì vẫn là mẹ").contains("Tới lượt: mẹ");
        tap(second, "Xong");
        assertThat(tickAt(Instant.parse("2026-11-04T13:00:05Z")).getFirst().text()).contains("Tới lượt: Nam");
    }

    @Test
    void turnsNeedTimeAndTwoPeople() {
        assertThat(say("mẹ và Nam luân phiên rửa bát")).contains("Mấy giờ");
        assertThat(say("luân phiên rửa bát: mẹ mỗi ngày 20h")).contains("từ 2 đến 10 tên");
    }

    @Test
    void mergesRemindersDueTogether() {
        say("nhắc tôi 9h gọi thợ");
        say("nhắc tôi 9h uống nước");
        say("nhắc tôi 9h30 họp");
        var sent = tickAt(MORNING.plus(Duration.ofHours(1)));
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Đến giờ 2 việc", "Gọi thợ", "Uống nước").doesNotContain("Họp");
        tap(sent.getFirst(), "Gọi thợ");
        var left = tg.last(chat);
        assertThat(left.text()).contains("Xong: Gọi thợ");
        assertThat(left.buttons()).hasSize(1);
        tap(left, "+15 phút");
        assertThat(tg.last(chat).buttons()).isEmpty();
        assertThat(nextFire()).isEqualTo(MORNING.plus(Duration.ofMinutes(75)));
    }

    @Test
    void naggingReminderKeepsItsOwnMessage() {
        say("nhắc tôi 9h uống thuốc, nhắc đến khi nào xong thì thôi");
        say("nhắc tôi 9h gọi thợ");
        assertThat(tickAt(MORNING.plus(Duration.ofHours(1)))).hasSize(2);
    }

    @Test
    void asksAfterFiveIgnoredTimesAndStopsAskingWhenKept() {
        say("nhắc tôi mỗi ngày 9h tưới cây");
        for (int day = 0; day < 5; day++) assertThat(dailyText(day)).doesNotContain("chưa bấm gì");
        var asked = tickAt(MORNING.plus(Duration.ofDays(5)).plusSeconds(3605)).getFirst();
        assertThat(asked.text()).contains("5 lần gần đây");
        tap(asked, "Giữ");
        for (int day = 6; day < 30; day++) assertThat(dailyText(day)).doesNotContain("chưa bấm gì");
    }

    private String dailyText(int day) {
        return tickAt(MORNING.plus(Duration.ofDays(day)).plusSeconds(3605)).getFirst().text();
    }

    @Test
    void nothingIsLostOrRepeatedWhenTheBotStopsMidway() {
        say("nhắc tôi 9h gọi thợ");
        say("nhắc tôi 9h uống nước");
        Instant nine = MORNING.plus(Duration.ofHours(1));
        clock.set(nine);
        // Nhận việc xong thì bot tắt, chưa kịp gửi
        assertThat(dispatch.claimDue(50)).hasSize(2);
        assertThat(tickAt(nine.plusSeconds(30))).isEmpty();
        var sent = tickAt(nine.plus(Duration.ofMinutes(6)));
        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().text()).contains("Gọi thợ", "Uống nước");
        assertThat(tickAt(nine.plus(Duration.ofMinutes(20)))).isEmpty();
    }

    @Test
    void mergedMessageIsRetriedAsAWholeWhenTheNetworkFails() {
        say("nhắc tôi 9h gọi thợ");
        say("nhắc tôi 9h uống nước");
        tg.failFor(chat, ChannelException.Kind.TEMPORARY);
        assertThat(tickAt(MORNING.plus(Duration.ofHours(1)))).isEmpty();
        tg.clearFailures();
        assertThat(tickAt(MORNING.plus(Duration.ofMinutes(65)))).hasSize(1);
        assertThat(tickAt(MORNING.plus(Duration.ofMinutes(90)))).isEmpty();
    }
}
