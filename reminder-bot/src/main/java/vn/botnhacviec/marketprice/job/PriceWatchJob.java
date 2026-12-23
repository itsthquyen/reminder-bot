package vn.botnhacviec.marketprice.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.marketprice.service.PriceWatchService;

import java.time.Duration;
import java.time.Instant;

/** Giá đổi chậm nên chỉ xem lại mỗi vài phút. */
@Component
public class PriceWatchJob implements FeatureJob {

    private static final Duration INTERVAL = Duration.ofMinutes(5);

    private final PriceWatchService watches;
    private final TimeProvider time;
    private Instant checkedAt = Instant.EPOCH;

    public PriceWatchJob(PriceWatchService watches, TimeProvider time) {
        this.watches = watches;
        this.time = time;
    }

    @Override
    public void runDue() {
        Instant now = time.now();
        if (now.isBefore(checkedAt.plus(INTERVAL)) && !now.isBefore(checkedAt)) return;
        checkedAt = now;
        watches.sendDue();
    }
}
