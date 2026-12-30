package vn.botnhacviec.insight.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.repository.BudgetExclusionRepository;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.domain.MoneyAlertSetting;
import vn.botnhacviec.insight.dto.UnusualSpending;
import vn.botnhacviec.insight.repository.MoneyAlertSettingRepository;
import vn.botnhacviec.insight.repository.SpendingAlertRepository;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.insight.utils.WeeklyButtons;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

@Service
public class MoneyAlertServiceImpl implements MoneyAlertService {

    private final MoneyAlertSettingRepository settings;
    private final SpendingAlertRepository alerts;
    private final BudgetExclusionRepository exclusions;
    private final BudgetService budgets;
    private final SpendingInsightService insights;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;
    private final ApplicationEventPublisher events;
    private Instant unusualCheckedAt = Instant.EPOCH;

    public MoneyAlertServiceImpl(MoneyAlertSettingRepository settings, SpendingAlertRepository alerts, BudgetExclusionRepository exclusions,
                                 BudgetService budgets, SpendingInsightService insights, UserNotificationService notifications,
                                 AppUserRepository users, TimeProvider time, TransactionTemplate transactions, ApplicationEventPublisher events) {
        this.settings = settings;
        this.alerts = alerts;
        this.exclusions = exclusions;
        this.budgets = budgets;
        this.insights = insights;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
        this.events = events;
    }

    @Override
    @Transactional(readOnly = true)
    public MoneyAlertSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new MoneyAlertSetting(userId));
    }

    @Override
    @Transactional
    public MoneyAlertSetting change(long userId, Consumer<MoneyAlertSetting> change) {
        var setting = settings.findById(userId).orElseGet(() -> new MoneyAlertSetting(userId));
        change.accept(setting);
        return settings.save(setting);
    }

    @Override
    @Transactional
    public void muteBudget(long userId, LocalDate today, String category) {
        LocalDate month = today.withDayOfMonth(1);
        var names = category != null ? List.of(category) : budgets.limits(userId, today).stream().map(BudgetLimit::category).toList();
        names.forEach(name -> alerts.muteBudget(userId, month, name));
    }

    @Override
    @Transactional
    public void unmuteBudgets(long userId, LocalDate today) {
        alerts.unmuteBudgets(userId, today.withDayOfMonth(1));
    }

    @Override
    @Transactional
    public void muteUnusual(long userId, LocalDate today, String category) {
        alerts.saveUnusual(userId, today.withDayOfMonth(1), category, true);
    }

    @Override
    @Transactional
    public void excludeFromBudget(long userId, long entryId, boolean excluded) {
        exclusions.delete(userId, entryId);
        if (excluded) exclusions.insert(userId, entryId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> monthlyReaders() {
        return settings.findByMonthlyOnTrue().stream().map(MoneyAlertSetting::getUserId).toList();
    }

    @Override
    @Transactional
    public boolean claimMonthly(long userId, LocalDate day) {
        return settings.claimMonthly(userId, day) == 1;
    }

    @Override
    public int sendWeekly() {
        int sent = 0;
        // Hai ngày liền kề vì người ở múi giờ khác có thể đã sang ngày
        for (int day = 1; day <= 7; day++) for (var setting : settings.findByWeeklyDay(day)) {
            LocalDateTime now = localNow(setting.getUserId());
            if (now == null || now.getDayOfWeek().getValue() != day) continue;
            LocalDateTime due = now.toLocalDate().atTime(setting.getWeeklyAt());
            if (now.isBefore(due) || now.isAfter(due.plusMinutes(InsightConstants.WEEKLY_WINDOW_MINUTES))) continue;
            Integer claimed = transactions.execute(tx -> settings.claimWeekly(setting.getUserId(), now.toLocalDate()));
            if (claimed == null || claimed == 0) continue;
            notifications.send(setting.getUserId(), WeeklyButtons.under(insights.weeklyReport(setting.getUserId(), now.toLocalDate(),
                    setting.isWeeklyShort())), FeatureKind.MONEY_REPORT, InsightConstants.WEEKLY_STEP, "");
            events.publishEvent(new NoticeSent(setting.getUserId(), NoticeTopic.WEEKLY, now.toLocalDate()));
            sent++;
        }
        return sent;
    }

    @Override
    public int sendUnusual() {
        Instant now = time.now();
        if (now.isBefore(unusualCheckedAt.plusSeconds(InsightConstants.UNUSUAL_CHECK_MINUTES * TimeUnits.SECONDS_PER_MINUTE))
                && !now.isBefore(unusualCheckedAt)) return 0;
        unusualCheckedAt = now;
        int sent = 0;
        for (var setting : settings.findByUnusualTrueAndUnusualNowTrue()) {
            LocalDateTime local = localNow(setting.getUserId());
            if (local != null) sent += reportUnusual(setting.getUserId(), local.toLocalDate());
        }
        return sent;
    }

    private int reportUnusual(long userId, LocalDate today) {
        LocalDate month = today.withDayOfMonth(1);
        var reported = alerts.findReportedUnusual(userId, month);
        int sent = 0;
        for (UnusualSpending found : insights.unusual(userId, today)) {
            if (reported.contains(found.category())) continue;
            transactions.executeWithoutResult(tx -> alerts.saveUnusual(userId, month, found.category(), false));
            notifications.send(userId, OutgoingMessage.of(InsightMessages.UNUSUAL_ALERT.formatted(found.category(),
                    SpendingText.money(found.amount()), SpendingText.money(found.usual()))), FeatureKind.UNUSUAL_SPENDING,
                            InsightConstants.ALERTED_STEP, found.category());
            sent++;
        }
        return sent;
    }

    private LocalDateTime localNow(long userId) {
        return users.findById(userId).map(u -> time.nowIn(u.zone())).orElse(null);
    }
}
