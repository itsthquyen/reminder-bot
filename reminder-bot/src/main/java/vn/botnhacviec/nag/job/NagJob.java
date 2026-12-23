package vn.botnhacviec.nag.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.nag.service.NagService;

@Component
public class NagJob implements FeatureJob {

    private final NagService nags;

    public NagJob(NagService nags) {
        this.nags = nags;
    }

    @Override
    public void runDue() {
        nags.sendDue();
    }
}
