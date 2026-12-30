package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.insight.constants.InsightCodes;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.constants.InsightWords;
import vn.botnhacviec.insight.domain.MoneyAlertSetting;
import vn.botnhacviec.insight.service.BudgetFocusService;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.MoneyHabitService;
import vn.botnhacviec.insight.service.MonthlyReportService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.insight.utils.WeeklyButtons;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.insight.constants.InsightPatterns.*;

/** Mức báo của hạn mức và tổng kết tiền hằng tuần. */
@Service
public class MoneyReportHandlerImpl implements FeatureHandler {

    private static final List<String> DAY_CODES = List.of("MO", "TU", "WE", "TH", "FR", "SA", "SU");

    private final MoneyAlertService alerts;
    private final SpendingInsightService insights;
    private final BudgetService budgets;
    private final BudgetFocusService topics;
    private final FeatureContextService contexts;
    private final VietnameseTimeParser parser;
    private final ExpenseEntryService book;
    private final MoneyHabitService habits;
    private final MonthlyReportService monthly;

    public MoneyReportHandlerImpl(MoneyAlertService alerts, SpendingInsightService insights, BudgetService budgets, BudgetFocusService topics,
                                  FeatureContextService contexts, VietnameseTimeParser parser, ExpenseEntryService book,
                                  MoneyHabitService habits, MonthlyReportService monthly) {
        this.alerts = alerts;
        this.insights = insights;
        this.budgets = budgets;
        this.topics = topics;
        this.contexts = contexts;
        this.parser = parser;
        this.book = book;
        this.habits = habits;
        this.monthly = monthly;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.MONEY_REPORT;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        var habit = habits.say(message);
        if (habit.isPresent()) return habit;
        var month = monthly.say(message);
        if (month.isPresent()) return month;
        if (WEEKLY_ON.matcher(said).matches()) return Optional.of(turnOn(message));
        if (WEEKLY_OFF.matcher(said).matches()) return Optional.of(turnOff(message));
        if (WEEKLY_SHOW.matcher(said).matches() && said.contains(InsightWords.TUAN)) return Optional.of(show(message, message.today(), null));
        var wrong = WRONG_CATEGORY.matcher(said);
        if (wrong.matches() && wrong.group(1) != null
                && ExpenseCategory.find(wrong.group(2)) != null) return retag(message, message.original(wrong, 2),
                ExpenseCategory.find(wrong.group(2)));
        if (LIST_LIMITS.matcher(said).matches()) return Optional.of(FeatureResult.command(InsightMessages.LIMITS_COMMAND));
        String focus = topics.current(message);
        return focus == null ? alertLevel(message, null) : alertLevel(message, focus).or(() -> limit(message, focus)).or(() -> entries(message, focus));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        return monthly.press(message, data).or(() -> habits.press(message, data));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        return context.at(InsightConstants.WEEKLY_STEP) ? weekly(message) : Optional.empty();
    }

    /** “khoản vừa rồi tính sai nhóm, là đi lại”. */
    private Optional<FeatureResult> retag(FeatureMessage message, String named, ExpenseCategory category) {
        var latest = book.latest(message.userId(), 1);
        if (latest.isEmpty()) return Optional.empty();
        return Optional.of(FeatureResult.of(InsightCodes.EXPENSE_CATEGORY).with(ResultFields.CATEGORY, named)
                .say(book.tagEntry(message.userId(), latest.getFirst().id(), category.group())));
    }

    // ------------------------------------------------------------------ mức báo

    private Optional<FeatureResult> alertLevel(FeatureMessage message, String focus) {
        String said = message.folded();
        var percent = ALERT_PERCENT.matcher(said);
        if (percent.matches()) return Optional.of(level(message, focus, Integer.parseInt(percent.group(1))).with(ResultFields.PERCENT, percent.group(1)));
        if (ALERT_NEAR.matcher(said).matches()) return Optional.of(level(message, focus, InsightConstants.NEAR_PERCENT));
        if (ALERT_OVER.matcher(said).matches()) return Optional.of(level(message, focus, InsightConstants.FULL_PERCENT)
                .with(ResultFields.PERCENT, InsightConstants.FULL_PERCENT));
        if (ALERT_ONCE.matcher(said).matches()) {
            alerts.change(message.userId(), s -> s.setOnceOnly(true));
            return Optional.of(FeatureResult.of(InsightCodes.BUDGET_ALERT_SET).with(ResultFields.ONCE, true).say(InsightMessages.ALERT_ONCE));
        }
        boolean named = said.contains(InsightWords.HAN_MUC);
        if (ALERT_OFF.matcher(said).matches() && (focus != null || named)) {
            alerts.muteBudget(message.userId(), message.today(), focus);
            return Optional.of(FeatureResult.of(InsightCodes.BUDGET_ALERT_OFF).with(ResultFields.CATEGORY, field(focus))
                    .say(InsightMessages.ALERT_OFF.formatted(focus == null ? InsightMessages.ALERT_ALL : focus)));
        }
        if (focus == null || !ALERT_STATUS.matcher(said).matches()) return Optional.empty();
        return Optional.of(status(message));
    }

    private FeatureResult level(FeatureMessage message, String focus, int wanted) {
        int percent = Math.clamp(wanted, InsightConstants.MIN_PERCENT, InsightConstants.FULL_PERCENT);
        alerts.change(message.userId(), s -> s.setPercent(percent));
        alerts.unmuteBudgets(message.userId(), message.today());
        return FeatureResult.of(InsightCodes.BUDGET_ALERT_SET).with(ResultFields.CATEGORY, field(focus)).say(InsightMessages.ALERT_PERCENT.formatted(percent));
    }

    private FeatureResult status(FeatureMessage message) {
        int percent = alerts.setting(message.userId()).getPercent();
        String near = budgets.limits(message.userId(), message.today()).stream().filter(l -> l.spent() * 100 >= l.amount() * percent)
                .map(BudgetLimit::category).collect(Collectors.joining(", "));
        return FeatureResult.of(InsightCodes.BUDGET_ALERT_STATUS)
                .say(InsightMessages.ALERT_STATUS.formatted(percent, near.isEmpty() ? InsightMessages.ALERT_STATUS_NONE : near));
    }

    // ------------------------------------------------------------------ đổi hạn mức đang nói tới

    private Optional<FeatureResult> limit(FeatureMessage message, String focus) {
        String said = message.folded();
        var raise = RAISE.matcher(said);
        if (raise.matches()) return changeLimit(message, focus, raise);
        var other = SAME_FOR.matcher(said);
        if (other.matches()) {
            var category = ExpenseCategory.find(other.group(1));
            var amount = MoneyWordsReader.first(message.text());
            if (category != null && amount.isPresent()) return Optional.of(set(message.original(other, 1), category.name(), amount.getAsLong()));
        }
        if (NEXT_MONTH_SAME.matcher(said).matches()) return Optional.of(repeat(message, focus));
        if (!DAILY_UNTIL_END.matcher(said).matches()) return Optional.empty();
        return insights.allowance(message.userId(), BudgetPatterns.ALL.equals(focus) ? null : focus, message.today())
                .map(a -> FeatureResult.of(InsightCodes.BUDGET_DAILY).with(ResultFields.CATEGORY, field(focus))
                .say(a.left() <= 0 ? InsightMessages.DAILY_OVER.formatted(money(a.limit()), money(-a.left()))
                        : InsightMessages.DAILY.formatted(InsightMessages.CATEGORY.formatted(focus), money(a.perDay()), "",
                                money(a.limit()), money(a.spent()), money(a.left()), a.daysLeft())));
    }

    /** Các khoản đã làm hạn mức này gần hết. */
    private Optional<FeatureResult> entries(FeatureMessage message, String focus) {
        String said = message.folded();
        LocalDate first = message.today().withDayOfMonth(1);
        if (SHOW_ENTRIES.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_CATEGORY).with(ResultFields.CATEGORY, field(focus))
                .say(insights.entriesSince(message.userId(), focus, first, message.today())));
        if (LARGEST.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_LARGEST).with(ResultFields.CATEGORY, field(focus))
                .say(insights.describeLargest(message.userId(), focus, first, message.today())));
        if (!ACKNOWLEDGED.matcher(said).matches()) return Optional.empty();
        return Optional.of(FeatureResult.of(InsightCodes.ACK).say(InsightMessages.NOTED));
    }

    private Optional<FeatureResult> changeLimit(FeatureMessage message, String focus, Matcher raise) {
        var amount = MoneyWordsReader.first(message.text());
        if (amount.isEmpty()) return Optional.empty();
        boolean absolute = raise.group(2).equals(InsightWords.LEN) || raise.group(2).equals(InsightWords.XUONG);
        if (absolute) return Optional.of(set(field(focus), focus, amount.getAsLong()));
        long now = budgets.limits(message.userId(), message.today()).stream().filter(l -> l.category().equals(focus))
                .mapToLong(BudgetLimit::amount).findFirst().orElse(0);
        long next = raise.group(2).equals(InsightWords.THEM) ? now + amount.getAsLong() : now - amount.getAsLong();
        if (now == 0 || next <= 0) return Optional.of(FeatureResult.ask(InsightMessages.NO_LIMIT_TO_RAISE));
        return Optional.of(FeatureResult.of(InsightCodes.BUDGET_ADD).with(ResultFields.CATEGORY, field(focus))
                .with(ResultFields.AMOUNT, amount.getAsLong()).run(InsightMessages.RAISE_COMMAND.formatted(focus, next)));
    }

    private static FeatureResult set(String named, String category, long amount) {
        return FeatureResult.of(InsightCodes.BUDGET_SET).with(ResultFields.CATEGORY, named).with(ResultFields.AMOUNT, amount)
                .run(InsightMessages.RAISE_COMMAND.formatted(category, amount));
    }

    private FeatureResult repeat(FeatureMessage message, String focus) {
        var current = budgets.limits(message.userId(), message.today()).stream().filter(l -> l.category().equals(focus)).findFirst();
        if (current.isEmpty()) return FeatureResult.ask(InsightMessages.NO_LIMIT_TO_REPEAT);
        LocalDate next = message.today().withDayOfMonth(1).plusMonths(1);
        long existing = budgets.limits(message.userId(), next).stream().filter(l -> l.category().equals(focus)).mapToLong(BudgetLimit::id)
                .findFirst().orElse(0);
        budgets.setLimit(message.userId(), next, focus, current.get().amount(), existing);
        return FeatureResult.of(InsightCodes.BUDGET_REPEAT).with(ResultFields.CATEGORY, field(focus))
                .say(InsightMessages.REPEATED.formatted(focus, money(current.get().amount())));
    }

    private static String field(String category) {
        return BudgetPatterns.ALL.equals(category) ? "all" : category;
    }

    // ------------------------------------------------------------------ tổng kết tuần

    private Optional<FeatureResult> weekly(FeatureMessage message) {
        String said = message.folded();
        if (WEEKLY_SHOW.matcher(said).matches()) return Optional.of(show(message, message.today(), null));
        if (WEEKLY_LAST.matcher(said).matches()) return Optional.of(show(message, message.today().minusWeeks(1), "previous"));
        if (OFF.matcher(said).matches()) return Optional.of(turnOff(message));
        if (WEEKLY_SKIP.matcher(said).matches()) return Optional.of(skip(message));
        if (STYLE_SHORT.matcher(said).matches()) return Optional.of(change(message, s -> s.setWeeklyShort(true),
                InsightMessages.WEEKLY_SHORT).with(ResultFields.STYLE, "short"));
        if (STYLE_FULL.matcher(said).matches()) return Optional.of(change(message, s -> s.setWeeklyShort(false), InsightMessages.WEEKLY_SET)
                .with(ResultFields.STYLE, "full"));
        if (WITH_COMPARE.matcher(said).matches()) return Optional.of(change(message, s -> { }, InsightMessages.WEEKLY_COMPARED)
                .with(ResultFields.COMPARE, true));
        if (WITH_CHART.matcher(said).matches()) return Optional.of(change(message, s -> { }, InsightMessages.WEEKLY_CHART).with(ResultFields.CHART, true));
        if (WITH_DEBTS.matcher(said).matches()) return Optional.of(change(message, s -> s.setWeeklyShort(false), InsightMessages.WEEKLY_SET)
                .with(ResultFields.DEBTS, true));
        if (WITH_BILLS_TOO.matcher(said).matches()) return Optional.of(change(message, s -> s.setWeeklyShort(false),
                InsightMessages.WEEKLY_SET).with(ResultFields.BILLS, true));
        if (WEEKLY_TIME.matcher(said).matches()) return time(message);
        return weeklyDetail(message);
    }

    private Optional<FeatureResult> weeklyDetail(FeatureMessage message) {
        LocalDate monday = message.today().with(DayOfWeek.MONDAY);
        if (LARGEST.matcher(message.folded()).matches()) {
            contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
            return Optional.of(FeatureResult.of(InsightCodes.REPORT_LARGEST).with(ResultFields.RANGE, "week")
                    .say(insights.describeLargest(message.userId(), null, monday, message.today())));
        }
        var asked = DAILY_CATEGORY.matcher(message.folded());
        var category = asked.matches() ? ExpenseCategory.find(asked.group(1)) : null;
        if (category == null) return Optional.empty();
        contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
        return Optional.of(FeatureResult.of(InsightCodes.REPORT_CATEGORY).with(ResultFields.CATEGORY, message.original(asked, 1))
                .with(ResultFields.RANGE, "week")
                .say(insights.entriesSince(message.userId(), category.name(), monday, message.today())));
    }

    private FeatureResult turnOn(FeatureMessage message) {
        var at = when(message);
        var setting = alerts.change(message.userId(), s -> {
            if (s.getWeeklyDay() == null || at.isPresent()) s.setWeeklyDay(at.orElseGet(() -> message.today()
                    .with(InsightConstants.WEEKLY_DAY).atTime(InsightConstants.WEEKLY_AT)).getDayOfWeek().getValue());
            if (at.isPresent() && CLOCK.matcher(message.folded()).find()) s.setWeeklyAt(at.get().toLocalTime());
        });
        contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
        return FeatureResult.of(InsightCodes.WEEKLY_REPORT_ON).say(describe(setting));
    }

    private Optional<LocalDateTime> when(FeatureMessage message) {
        if (!WEEKLY_DAY.matcher(message.folded()).find()) return Optional.empty();
        return Optional.ofNullable(parser.parse(message.text(), message.now()).eventAt());
    }

    private Optional<FeatureResult> time(FeatureMessage message) {
        var at = parser.parse(message.text(), message.now()).eventAt();
        if (at == null) return Optional.empty();
        boolean day = WEEKLY_DAY.matcher(message.folded()).find();
        boolean clock = CLOCK.matcher(message.folded()).find();
        var setting = alerts.change(message.userId(), s -> {
            if (day || s.getWeeklyDay() == null) s.setWeeklyDay(day ? at.getDayOfWeek().getValue() : InsightConstants.WEEKLY_DAY.getValue());
            if (clock || day && !at.toLocalTime().equals(LocalTime.MIDNIGHT)) s.setWeeklyAt(at.toLocalTime());
        });
        contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
        return Optional.of(FeatureResult.of(InsightCodes.WEEKLY_REPORT_SET).with(ResultFields.DAY, day ? DAY_CODES.get(at.getDayOfWeek().getValue() - 1) : null)
                .with(ResultFields.TIME, clock ? at.toLocalTime() : null).say(describe(setting)));
    }

    private FeatureResult change(FeatureMessage message, Consumer<MoneyAlertSetting> change, String text) {
        alerts.change(message.userId(), change);
        contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
        return FeatureResult.of(InsightCodes.WEEKLY_REPORT_SET).say(text);
    }

    private FeatureResult turnOff(FeatureMessage message) {
        alerts.change(message.userId(), s -> s.setWeeklyDay(null));
        return FeatureResult.of(InsightCodes.WEEKLY_REPORT_OFF).say(InsightMessages.WEEKLY_OFF);
    }

    /** Coi như lần gửi sắp tới đã gửi rồi. */
    private FeatureResult skip(FeatureMessage message) {
        alerts.change(message.userId(), s -> {
            if (s.getWeeklyDay() != null) s.setLastWeeklyOn(message.today().with(TemporalAdjusters.nextOrSame(DayOfWeek.of(s.getWeeklyDay()))));
        });
        return FeatureResult.of(InsightCodes.WEEKLY_REPORT_SKIP).say(InsightMessages.WEEKLY_SKIP);
    }

    private FeatureResult show(FeatureMessage message, LocalDate day, String week) {
        contexts.open(message.accountId(), kind(), InsightConstants.WEEKLY_STEP, "");
        return FeatureResult.of(InsightCodes.WEEKLY_REPORT_SHOW).with(ResultFields.WEEK, week)
                .say(WeeklyButtons.under(insights.weeklyReport(message.userId(), day, false)));
    }

    static String describe(MoneyAlertSetting setting) {
        return InsightMessages.WEEKLY_ON.formatted(VnFormat.dayName(DayOfWeek.of(setting.getWeeklyDay())), VnFormat.time(setting.getWeeklyAt()));
    }
}
