package vn.botnhacviec.watch;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.watch.service.impl.SchedulerPulseImpl;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Việc theo giờ kẹt thì /actuator/health phải báo hỏng, để máy chủ bật lại bot. */
class SchedulerPulseTest {

    @Test
    void healthGoesDownOnlyWhenTheSchedulerStops() {
        var clock = new MutableClock(Instant.parse("2026-12-30T05:00:00Z"));
        var pulse = new SchedulerPulseImpl(new TimeProvider(clock), true);
        var health = new SchedulerHealth(pulse);
        assertThat(health.health().getStatus()).as("vừa khởi động").isEqualTo(Status.UP);
        clock.advance(Duration.ofMinutes(9));
        pulse.beat();
        clock.advance(Duration.ofMinutes(9));
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        clock.advance(Duration.ofMinutes(2));
        assertThat(health.health().getStatus()).as("11 phút không việc nào chạy").isEqualTo(Status.DOWN);
        pulse.beat();
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        assertThat(new SchedulerPulseImpl(new TimeProvider(clock), false).alive()).isTrue();
    }
}
