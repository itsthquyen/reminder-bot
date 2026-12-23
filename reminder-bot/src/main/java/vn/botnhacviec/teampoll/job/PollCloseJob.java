package vn.botnhacviec.teampoll.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.teampoll.service.TeamPollService;

/** Chốt các bình chọn đã hẹn giờ. */
@Component
public class PollCloseJob implements FeatureJob {

    private final TeamPollService polls;

    public PollCloseJob(TeamPollService polls) {
        this.polls = polls;
    }

    @Override
    public void runDue() {
        polls.closeDue();
    }
}
