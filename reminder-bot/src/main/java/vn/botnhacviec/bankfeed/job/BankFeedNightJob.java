package vn.botnhacviec.bankfeed.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.feature.service.FeatureJob;

/** Sáng ra báo các giao dịch ban đêm đã gom lại. */
@Component
public class BankFeedNightJob implements FeatureJob {

    private final BankFeedService feed;

    public BankFeedNightJob(BankFeedService feed) {
        this.feed = feed;
    }

    @Override
    public void runDue() {
        if (feed.enabled()) feed.tellNight();
    }
}
