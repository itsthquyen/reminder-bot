package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.constants.BudgetConstants;
import vn.botnhacviec.budget.service.BudgetAlertPolicy;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.domain.MoneyAlertSetting;
import vn.botnhacviec.insight.repository.MoneyAlertSettingRepository;
import vn.botnhacviec.insight.repository.SpendingAlertRepository;

import java.time.LocalDate;

@Service
@Transactional
public class BudgetAlertPolicyImpl implements BudgetAlertPolicy {

    private final MoneyAlertSettingRepository settings;
    private final SpendingAlertRepository alerts;
    private final TimeProvider time;

    public BudgetAlertPolicyImpl(MoneyAlertSettingRepository settings, SpendingAlertRepository alerts, TimeProvider time) {
        this.settings = settings;
        this.alerts = alerts;
        this.time = time;
    }

    @Override
    public long threshold(long userId, long limit) {
        return BudgetConstants.threshold(limit, setting(userId).getPercent());
    }

    @Override
    public boolean shouldWarn(long userId, LocalDate date, String category, long limit, long spent) {
        var setting = setting(userId);
        if (spent < BudgetConstants.threshold(limit, setting.getPercent())) return false;
        LocalDate month = date.withDayOfMonth(1);
        if (alerts.isBudgetMuted(userId, month, category)) return false;
        int level = spent >= limit ? InsightConstants.FULL_PERCENT : setting.getPercent();
        if (setting.isOnceOnly() && alerts.findShownPercent(userId, month, category) >= level) return false;
        alerts.saveShownPercent(userId, month, category, level, time.now().getEpochSecond());
        return true;
    }

    private MoneyAlertSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new MoneyAlertSetting(userId));
    }
}
