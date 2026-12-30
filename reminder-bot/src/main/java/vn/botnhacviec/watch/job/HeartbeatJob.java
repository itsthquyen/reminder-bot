package vn.botnhacviec.watch.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.botnhacviec.watch.service.HeartbeatService;

/** Cứ năm phút báo một nhịp. */
@Component
public class HeartbeatJob {

    private final HeartbeatService heartbeat;

    public HeartbeatJob(HeartbeatService heartbeat) {
        this.heartbeat = heartbeat;
    }

    @Scheduled(fixedDelayString = "5m", initialDelayString = "30s")
    public void beat() {
        heartbeat.beat();
    }
}
