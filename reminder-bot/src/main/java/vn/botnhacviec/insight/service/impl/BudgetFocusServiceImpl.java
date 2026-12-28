package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.repository.SpendingAlertRepository;
import vn.botnhacviec.insight.service.BudgetFocusService;

@Service
public class BudgetFocusServiceImpl implements BudgetFocusService {

    private final FinanceFocusService finance;
    private final FeatureContextService contexts;
    private final SpendingAlertRepository alerts;
    private final TimeProvider time;

    public BudgetFocusServiceImpl(FinanceFocusService finance, FeatureContextService contexts, SpendingAlertRepository alerts, TimeProvider time) {
        this.finance = finance;
        this.contexts = contexts;
        this.alerts = alerts;
        this.time = time;
    }

    @Override
    public String current(FeatureMessage message) {
        var talking = contexts.current(message.accountId());
        String focus = finance.budgetFocus(message.userId(), message.accountId());
        if (focus != null) {
            // Sổ thu chi quên hạn mức ngay khi đổi chuyện, nên ghi nhớ riêng ở đây
            if (talking.isEmpty()) contexts.open(message.accountId(), FeatureKind.MONEY_REPORT, InsightConstants.LIMIT_STEP, focus);
            return focus;
        }
        if (talking.isPresent() && talking.get().kind() == FeatureKind.MONEY_REPORT
                && talking.get().at(InsightConstants.LIMIT_STEP)) return talking.get().value();
        if (talking.isPresent() && talking.get().kind() == FeatureKind.DAILY_ALLOWANCE) return BudgetPatterns.ALL;
        return alerts.findLastWarned(message.userId(), message.today().withDayOfMonth(1), time.now()
                .getEpochSecond() - InsightConstants.WARNED_SECONDS).orElse(null);
    }
}
