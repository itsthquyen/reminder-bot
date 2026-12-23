package vn.botnhacviec.teamfund.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.teamfund.service.TeamFundService;

import java.time.Duration;
import java.time.Instant;

/** Nhắc hạn đóng quỹ, mỗi giờ xem một lần. */
@Component
public class FundJob implements FeatureJob {

    private static final Duration INTERVAL = Duration.ofHours(1);

    private final TeamFundService funds;
    private final TimeProvider time;
    private Instant checkedAt = Instant.EPOCH;

    public FundJob(TeamFundService funds, TimeProvider time) {
        this.funds = funds;
        this.time = time;
    }

    @Override
    public void runDue() {
        Instant now = time.now();
        if (now.isBefore(checkedAt.plus(INTERVAL)) && !now.isBefore(checkedAt)) return;
        checkedAt = now;
        funds.runDue();
    }
}
