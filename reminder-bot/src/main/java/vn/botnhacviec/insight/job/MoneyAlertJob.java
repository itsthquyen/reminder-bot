package vn.botnhacviec.insight.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.MoneyHabitService;
import vn.botnhacviec.insight.service.MonthlyReportService;

/** Gửi tổng kết tuần, tổng kết tháng, chi bất thường và nhắc ghi sổ cuối ngày khi tới lúc. */
@Component
public class MoneyAlertJob implements FeatureJob {

    private final MoneyAlertService alerts;
    private final MoneyHabitService habits;
    private final MonthlyReportService monthly;

    public MoneyAlertJob(MoneyAlertService alerts, MoneyHabitService habits, MonthlyReportService monthly) {
        this.alerts = alerts;
        this.habits = habits;
        this.monthly = monthly;
    }

    @Override
    public void runDue() {
        alerts.sendWeekly();
        monthly.sendDue();
        alerts.sendUnusual();
        habits.sendEvening();
    }
}
