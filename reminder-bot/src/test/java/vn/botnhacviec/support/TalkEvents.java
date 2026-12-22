package vn.botnhacviec.support;

import vn.botnhacviec.reminder.job.ReminderDispatchJob;

import java.time.Duration;
import java.time.Instant;

/** Dựng lại các sự kiện không phải tin nhắn trong bộ hội thoại: tới giờ nhắc, hết giờ, bot hỏi trước. */
public class TalkEvents {

    /** 00:00 ngày 16/12/2026 giờ Việt Nam. */
    private static final Instant MIDNIGHT = Instant.parse("2026-12-15T17:00:00Z");

    private final MutableClock clock;
    private final ReminderDispatchJob reminders;

    public TalkEvents(MutableClock clock, ReminderDispatchJob reminders) {
        this.clock = clock;
        this.reminders = reminders;
    }

    /** false nếu chưa dựng được sự kiện này, đoạn đó sẽ được bỏ qua. */
    public boolean happen(String chat, String event) {
        if (!event.matches("\\d\\d:\\d\\d")) return false;
        String[] hm = event.split(":");
        Instant at = MIDNIGHT.plus(Duration.ofMinutes(Integer.parseInt(hm[0]) * 60L + Integer.parseInt(hm[1]))).plusSeconds(10);
        // Giờ đã qua trong ngày thì lịch rơi vào ngày mai
        clock.set(at.isBefore(clock.instant()) ? at.plus(Duration.ofDays(1)) : at);
        reminders.tick();
        return true;
    }
}
