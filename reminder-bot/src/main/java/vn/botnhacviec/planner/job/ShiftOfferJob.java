package vn.botnhacviec.planner.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.planner.service.ShiftOfferService;

/** Định kỳ chuyển lượt mời nhận ca đã hết hạn. */
@Component
public class ShiftOfferJob implements FeatureJob {

    private final ShiftOfferService offers;

    public ShiftOfferJob(ShiftOfferService offers) {
        this.offers = offers;
    }

    @Override
    public void runDue() {
        offers.advanceDue();
    }
}
