package vn.botnhacviec.team.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.botnhacviec.team.service.TeamSummaryService;

/** Mỗi phút xem việc nhóm trễ hạn và tổng kết tuần. */
@Component
public class TeamSummaryJob {

    private final TeamSummaryService service;

    public TeamSummaryJob(TeamSummaryService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "1m", initialDelayString = "30s")
    public void tick() {
        service.run();
    }
}
