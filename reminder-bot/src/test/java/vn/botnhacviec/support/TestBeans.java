package vn.botnhacviec.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;

import java.time.Instant;

@TestConfiguration
public class TestBeans {

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock(Instant.parse("2026-12-15T03:00:00Z")); // 10:00 giờ Việt Nam
    }

    /** Telegram giả (có nút bấm). */
    @Bean
    @Primary
    public FakeChannelAdapter fakeChannelAdapter() {
        return new FakeChannelAdapter();
    }

    @Bean
    public TalkEvents talkEvents(MutableClock clock, ReminderDispatchJob reminders) {
        return new TalkEvents(clock, reminders);
    }

    /** AI giả (mặc định tắt). */
    @Bean
    public FakeClaude fakeClaude() {
        return new FakeClaude();
    }

    /** Zalo giả (không có nút bấm → bot gửi lựa chọn bằng số). */
    @Bean
    public FakeChannelAdapter fakeZalo() {
        return new FakeChannelAdapter(Channel.ZALO, false);
    }
}
