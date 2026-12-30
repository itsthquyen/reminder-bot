package vn.botnhacviec.insight.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.NoticeSent;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.insight.constants.InsightCodes;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.constants.MonthlyReportConstants;
import vn.botnhacviec.insight.constants.MonthlyReportMessages;
import vn.botnhacviec.insight.service.MonthlyReportService;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.insight.utils.MonthlyView;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.insight.constants.MonthlyReportConstants.*;

@Service
public class MonthlyReportServiceImpl implements MonthlyReportService {

    private final ExpenseReportRepository entries;
    private final SpendingInsightService insights;
    private final BudgetService budgets;
    private final MoneyAlertService alerts;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final TransactionTemplate transactions;
    private final ApplicationEventPublisher events;

    public MonthlyReportServiceImpl(ExpenseReportRepository entries, SpendingInsightService insights, BudgetService budgets, MoneyAlertService alerts,
            UserNotificationService notifications, AppUserRepository users, CryptoService crypto, TimeProvider time,
            TransactionTemplate transactions, ApplicationEventPublisher events) {
        this.entries = entries;
        this.insights = insights;
        this.budgets = budgets;
        this.alerts = alerts;
        this.notifications = notifications;
        this.users = users;
        this.crypto = crypto;
        this.time = time;
        this.transactions = transactions;
        this.events = events;
    }

    // ------------------------------------------------------------------ bằng lời và bằng nút

    @Override
    public Optional<FeatureResult> say(FeatureMessage message) {
        String said = message.folded();
        if (ON.matcher(said).matches() || OFF.matcher(said).matches()) {
            boolean on = ON.matcher(said).matches();
            turn(message.userId(), on);
            return Optional.of(on ? FeatureResult.of(InsightCodes.MONTHLY_REPORT_ON).say(MonthlyReportMessages.ON.formatted(VnFormat.time(AT)))
                    : FeatureResult.of(InsightCodes.MONTHLY_REPORT_OFF).say(MonthlyReportMessages.OFF));
        }
        var show = SHOW.matcher(said);
        if (!show.matches()) return Optional.empty();
        YearMonth month = month(show.group(1), YearMonth.from(message.today()));
        if (month == null) return Optional.empty();
        return Optional.of(FeatureResult.of(InsightCodes.MONTHLY_REPORT_SHOW).say(report(message.userId(), month, message.today())
                .orElse(OutgoingMessage.of(MonthlyReportMessages.NOTHING.formatted(month.getMonthValue())))));
    }

    /** “tháng 11” nói vào tháng 2 là tháng 11 năm ngoái. Null khi không có tháng đó. */
    private static YearMonth month(String word, YearMonth now) {
        if (word == null) return now;
        if (!Character.isDigit(word.charAt(0))) return now.minusMonths(1);
        int number = Integer.parseInt(word);
        if (number < 1 || number > 12) return null;
        YearMonth month = now.withMonth(number);
        return month.isAfter(now) ? month.minusYears(1) : month;
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (data.startsWith(SUGGEST)) return Optional.of(FeatureResult.command(InsightMessages.TOTAL_COMMAND
                .formatted(Long.parseLong(data.substring(SUGGEST.length())) + InsightMessages.DONG)));
        if (!data.equals(KEEP_LIMITS)) return Optional.empty();
        LocalDate today = message.today();
        var kept = transactions.execute(tx -> keepLimits(message.userId(), today));
        return Optional.of(FeatureResult.of(InsightCodes.BUDGET_REPEAT).say(kept == null || kept.isEmpty() ? MonthlyReportMessages.KEPT_NONE
                : MonthlyReportMessages.KEPT.formatted(String.join(", ", kept))));
    }

    private List<String> keepLimits(long userId, LocalDate today) {
        if (!budgets.limits(userId, today).isEmpty()) return List.of();
        List<String> kept = new ArrayList<>();
        for (BudgetLimit limit : budgets.limits(userId, today.minusMonths(1))) {
            budgets.setLimit(userId, today, limit.category(), limit.amount(), 0);
            kept.add(MonthlyView.amountOf(limit.category(), limit.amount()));
        }
        return kept;
    }

    // ------------------------------------------------------------------ nội dung

    @Override
    public Optional<OutgoingMessage> report(long userId, YearMonth month, LocalDate today) {
        boolean running = YearMonth.from(today).equals(month);
        LocalDate from = month.atDay(1);
        LocalDate until = running ? today.plusDays(1) : from.plusMonths(1);
        var rows = entries.findReportRows(userId, null, null, from, until);
        if (rows.isEmpty()) return Optional.empty();
        LocalDate before = from.minusMonths(1);
        LocalDate beforeUntil = running ? before.plusDays(Math.min(today.getDayOfMonth(), before.lengthOfMonth())) : from;
        var view = new MonthlyView(month, running, insights.totalsByCategory(userId, from, until, List.of()),
                insights.totalsByCategory(userId, before, beforeUntil, List.of()),
                rows.stream().filter(ExpenseRow::income).mapToLong(ExpenseRow::amount).sum());
        var largest = insights.largestSince(userId, null, from, until.minusDays(1))
                .filter(r -> !r.income()).map(r -> MonthlyView.largest(crypto.decryptText(r.label()), r.amount(), r.day())).orElse("");
        var limits = budgets.limits(userId, from);
        if (running) return Optional.of(view.message(largest, limits, "", null));
        boolean free = budgets.limits(userId, today).isEmpty();
        if (free && !limits.isEmpty()) return Optional.of(view.message(largest, limits, MonthlyReportMessages.KEEP_HINT, MonthlyView.keepButton()));
        long usual = insights.usualMonth(userId, from.plusMonths(1));
        return Optional.of(!free || usual <= 0 ? view.message(largest, limits, "", null)
                : view.message(largest, limits, MonthlyView.suggestion(usual), MonthlyView.suggestButton(usual)));
    }

    // ------------------------------------------------------------------ tự gửi

    @Override
    public boolean on(long userId) {
        return alerts.setting(userId).isMonthlyOn();
    }

    @Override
    public void turn(long userId, boolean on) {
        alerts.change(userId, s -> s.setMonthlyOn(on));
    }

    @Override
    public int sendDue() {
        int sent = 0;
        for (long userId : alerts.monthlyReaders()) {
            LocalDateTime now = users.findById(userId).map(u -> time.nowIn(u.zone())).orElse(null);
            if (now == null || now.getDayOfMonth() != 1 || now.toLocalTime().isBefore(AT) || !now.toLocalTime().isBefore(UNTIL)) continue;
            LocalDate today = now.toLocalDate();
            if (!alerts.claimMonthly(userId, today)) continue;
            var report = report(userId, YearMonth.from(today).minusMonths(1), today);
            if (report.isEmpty() || !notifications.send(userId, report.get(), FeatureKind.MONEY_REPORT, InsightConstants.MONTHLY_STEP, "")) continue;
            events.publishEvent(new NoticeSent(userId, NoticeTopic.MONTHLY, today));
            sent++;
        }
        return sent;
    }
}
