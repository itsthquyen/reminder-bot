package vn.botnhacviec.autopilot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Một câu “bật tự động”, tổng kết tháng, và việc bot tự hỏi khi người dùng không đọc nữa. */
class AutopilotFlowTest extends FlowTestBase {

    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired MutableClock clock;
    @Autowired FeatureTickJob features;
    @Autowired ApplicationEventPublisher events;
    @Autowired JdbcTemplate db;
    private String chat;

    @BeforeEach
    void setup() {
        at("2026-11-10T12:00");
        chat = UUID.randomUUID().toString();
        say("chào");
    }

    private void at(String local) {
        clock.set(LocalDateTime.parse(local).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
    }

    private String say(String text) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "An", text).withSourceId(UUID.randomUUID().toString()));
        return last().text();
    }

    private OutgoingMessage last() {
        return telegram.last(chat);
    }

    private String tap(String label) {
        var shown = last();
        String data = shown.buttons().stream().flatMap(List::stream).filter(b -> b.label().contains(label)).findFirst()
                .orElseThrow(() -> new AssertionError("không có nút “" + label + "” dưới: " + shown)).data();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "An", UUID.randomUUID().toString(), data, "1", shown.text()));
        return last().text();
    }

    private long user() {
        return db.queryForObject("select user_id from channel_account where external_user_id=?", Long.class, chat);
    }

    @Test
    void oneSentenceTurnsEverythingOnAndOff() {
        assertThat(say("bật tự động")).contains("Đã bật tự động", "✅ Tin nóng", "✅ Tổng kết tuần · 20:00", "✅ Tổng kết tháng · 08:00 mùng 1", "✅ Nhắc ghi chi tiêu · 21:00",
                "▫️ Tự ghi từ ngân hàng · chưa nối");
        assertThat(db.queryForObject("select count(*) from news_reader where user_id=? and enabled=true", Integer.class, user())).isEqualTo(2);
        assertThat(tap("Tin nóng")).contains("▫️ Tin nóng", "✅ Tổng kết tuần");
        assertThat(db.queryForObject("select count(*) from news_reader where user_id=? and enabled=true", Integer.class, user())).isZero();
        assertThat(say("tự động")).contains("Những việc mình tự làm", "▫️ Tin nóng");
        assertThat(say("tắt tự động")).contains("Đã tắt mọi tin tự gửi", "▫️ Tổng kết tháng").doesNotContain("✅");
        assertThat(say("/tudong")).contains("Những việc mình tự làm");
    }

    @Test
    void monthlySummaryArrivesOnTheFirstMorning() {
        assertThat(say("bật tổng kết tháng")).contains("Sáng mùng 1", "08:00");
        say("ăn trưa 500k");
        say("tiền nhà 3tr");
        at("2026-12-10T12:00");
        say("ăn tối 1tr2");
        say("tiền nhà 3tr");
        say("lương 15tr");
        say("ngân sách ăn uống 1tr");
        say("đồng ý");
        at("2027-01-01T07:59");
        int before = telegram.to(chat).size();
        features.tick();
        assertThat(telegram.to(chat)).hasSize(before);
        at("2027-01-01T08:00");
        features.tick();
        assertThat(last().text()).contains("Tổng kết tháng 12", "Chi 4.200.000", "nhiều hơn tháng 11 700.000", "Thu 15.000.000", "còn lại 10.800.000",
                "Tăng mạnh: Ăn uống +700.000", "Vượt hạn mức: Ăn uống 200.000", "Tháng này chưa có hạn mức");
        assertThat(last().table().header()).containsExactly("Nhóm", "Tháng 12", "Tháng 11");
        int after = telegram.to(chat).size();
        features.tick();
        assertThat(telegram.to(chat)).as("chỉ gửi một lần").hasSize(after);
        assertThat(tap("Giữ hạn mức")).contains("Đã đặt hạn mức tháng này như tháng trước", "Ăn uống 1.000.000");
        assertThat(say("tổng kết tháng trước")).contains("Tổng kết tháng 12");
        assertThat(say("tổng kết tháng 11")).contains("Tổng kết tháng 11", "Chi 3.500.000");
        assertThat(say("tắt tổng kết tháng")).contains("Đã tắt tổng kết tháng");
    }

    @Test
    void ignoredNoticesAreAskedAboutOnlyOnce() {
        long id = user();
        for (int day = 1; day <= 2; day++) events.publishEvent(new NoticeSent(id, NoticeTopic.NEWS, LocalDate.of(2026, 11, day)));
        events.publishEvent(new NoticeSent(id, NoticeTopic.NEWS, LocalDate.of(2026, 11, 2)));
        assertThat(last().text()).as("ba lần trong hai ngày thì chưa hỏi").doesNotContain("còn muốn nhận không");
        events.publishEvent(new NoticeSent(id, NoticeTopic.NEWS, LocalDate.of(2026, 11, 3)));
        assertThat(last().text()).contains("Ba ngày liền mình gửi bản gom tin nóng", "chỉ hỏi một lần");
        assertThat(tap("Vẫn gửi")).contains("vẫn gửi");
        int before = telegram.to(chat).size();
        for (int day = 4; day <= 9; day++) events.publishEvent(new NoticeSent(id, NoticeTopic.NEWS, LocalDate.of(2026, 11, day)));
        assertThat(telegram.to(chat)).hasSize(before);
    }

    @Test
    void usingAFeatureResetsTheCount() {
        long id = user();
        for (int week = 0; week < 2; week++) events.publishEvent(new NoticeSent(id, NoticeTopic.WEEKLY, LocalDate.of(2026, 11, 1).plusWeeks(week)));
        say("xem tổng kết tuần");
        int before = telegram.to(chat).size();
        for (int week = 2; week < 4; week++) events.publishEvent(new NoticeSent(id, NoticeTopic.WEEKLY, LocalDate.of(2026, 11, 1).plusWeeks(week)));
        assertThat(telegram.to(chat)).hasSize(before);
        events.publishEvent(new NoticeSent(id, NoticeTopic.WEEKLY, LocalDate.of(2026, 12, 1)));
        assertThat(last().text()).contains("Ba tuần liền");
        assertThat(tap("Tắt")).contains("Đã tắt “Tổng kết tuần”");
    }
}
