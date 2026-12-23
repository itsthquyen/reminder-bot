package vn.botnhacviec.insight.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.insight.service.MoneyAlertService;

/** Gửi tổng kết tuần và chi bất thường khi tới lúc. */
@Component
public class MoneyAlertJob implements FeatureJob {

    private final MoneyAlertService alerts;

    public MoneyAlertJob(MoneyAlertService alerts) {
        this.alerts = alerts;
    }

    @Override
    public void runDue() {
        alerts.sendWeekly();
        alerts.sendUnusual();
    }
}
