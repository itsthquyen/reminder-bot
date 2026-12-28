package vn.botnhacviec.feature.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;

import java.util.List;

/** Mỗi vòng quét chạy lần lượt việc theo giờ của các tính năng. Một việc lỗi không làm hỏng việc khác. */
@Component
public class FeatureTickJob {

    private static final Logger log = LoggerFactory.getLogger(FeatureTickJob.class);

    private final List<FeatureJob> jobs;

    public FeatureTickJob(List<FeatureJob> jobs) {
        this.jobs = jobs;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.poll-interval:30s}", initialDelayString = "15s")
    public void tick() {
        for (var job : jobs) {
            try {
                job.runDue();
            } catch (RuntimeException e) {
                log.error("Việc theo giờ {} lỗi", job.getClass().getSimpleName(), e);
            }
        }
    }
}
