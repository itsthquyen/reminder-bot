package vn.botnhacviec.insight.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.MoneyHabitService;

/** Gửi tổng kết tuần, chi bất thường và nhắc ghi sổ cuối ngày khi tới lúc. */
@Component
public class MoneyAlertJob implements FeatureJob {

    private final MoneyAlertService alerts;
    private final MoneyHabitService habits;

    public MoneyAlertJob(MoneyAlertService alerts, MoneyHabitService habits) {
        this.alerts = alerts;
        this.habits = habits;
    }

    @Override
    public void runDue() {
        alerts.sendWeekly();
        alerts.sendUnusual();
        habits.sendEvening();
    }
}
