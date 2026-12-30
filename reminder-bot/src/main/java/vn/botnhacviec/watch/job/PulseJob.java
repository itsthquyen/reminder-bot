package vn.botnhacviec.watch.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.botnhacviec.watch.service.SchedulerPulse;

/** Chạy chung luồng với mọi việc theo giờ khác, nên việc này còn chạy tức là luồng còn sống. */
@Component
public class PulseJob {

    private final SchedulerPulse pulse;

    public PulseJob(SchedulerPulse pulse) {
        this.pulse = pulse;
    }

    @Scheduled(fixedDelayString = "30s")
    public void beat() {
        pulse.beat();
    }
}
