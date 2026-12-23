package vn.botnhacviec.rent.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.rent.service.RentService;

import java.time.Duration;
import java.time.Instant;

/** Nhắc đóng tiền phòng, mỗi giờ xem một lần. */
@Component
public class RentJob implements FeatureJob {

    private static final Duration INTERVAL = Duration.ofHours(1);

    private final RentService rent;
    private final TimeProvider time;
    private Instant checkedAt = Instant.EPOCH;

    public RentJob(RentService rent, TimeProvider time) {
        this.rent = rent;
        this.time = time;
    }

    @Override
    public void runDue() {
        Instant now = time.now();
        if (now.isBefore(checkedAt.plus(INTERVAL)) && !now.isBefore(checkedAt)) return;
        checkedAt = now;
        rent.remindDue();
    }
}
