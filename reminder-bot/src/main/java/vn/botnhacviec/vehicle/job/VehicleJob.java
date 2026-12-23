package vn.botnhacviec.vehicle.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.vehicle.service.VehicleBookService;

import java.time.Duration;
import java.time.Instant;

/** Nhắc bảo dưỡng, giấy tờ xe. Việc tính theo ngày nên chỉ xem lại mỗi giờ. */
@Component
public class VehicleJob implements FeatureJob {

    private static final Duration INTERVAL = Duration.ofHours(1);

    private final VehicleBookService vehicles;
    private final TimeProvider time;
    private Instant checkedAt = Instant.EPOCH;

    public VehicleJob(VehicleBookService vehicles, TimeProvider time) {
        this.vehicles = vehicles;
        this.time = time;
    }

    @Override
    public void runDue() {
        Instant now = time.now();
        if (now.isBefore(checkedAt.plus(INTERVAL)) && !now.isBefore(checkedAt)) return;
        checkedAt = now;
        vehicles.sendDue();
    }
}
