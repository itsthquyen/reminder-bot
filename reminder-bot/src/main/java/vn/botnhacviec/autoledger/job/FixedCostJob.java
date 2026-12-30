package vn.botnhacviec.autoledger.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.autoledger.service.FixedCostService;
import vn.botnhacviec.feature.service.FeatureJob;

/** Sáng tới ngày thì ghi khoản cố định, tối hôm trước báo một câu. */
@Component
public class FixedCostJob implements FeatureJob {

    private final FixedCostService costs;

    public FixedCostJob(FixedCostService costs) {
        this.costs = costs;
    }

    @Override
    public void runDue() {
        costs.recordDue();
        costs.tellAhead();
    }
}
