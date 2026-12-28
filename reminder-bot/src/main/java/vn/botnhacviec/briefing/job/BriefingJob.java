package vn.botnhacviec.briefing.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.botnhacviec.briefing.service.BriefingService;

/** Mỗi phút xem ai tới giờ nhận bản tin. */
@Component
public class BriefingJob {

    private final BriefingService service;

    public BriefingJob(BriefingService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "1m", initialDelayString = "20s")
    public void tick() {
        service.run();
    }
}
