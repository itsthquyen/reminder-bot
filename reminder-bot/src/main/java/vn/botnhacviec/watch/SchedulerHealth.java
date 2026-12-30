package vn.botnhacviec.watch;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import vn.botnhacviec.watch.service.SchedulerPulse;

/** /actuator/health báo hỏng khi việc theo giờ đứng im, để máy chủ tự bật lại bot (ops/server/watch.sh). */
@Component
public class SchedulerHealth implements HealthIndicator {

    private final SchedulerPulse pulse;

    public SchedulerHealth(SchedulerPulse pulse) {
        this.pulse = pulse;
    }

    @Override
    public Health health() {
        return (pulse.alive() ? Health.up() : Health.down()).build();
    }
}
