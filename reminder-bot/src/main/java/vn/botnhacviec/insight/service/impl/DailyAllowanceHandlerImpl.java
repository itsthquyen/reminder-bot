package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.constants.BudgetConstants;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.insight.constants.InsightCodes;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.dto.Allowance;
import vn.botnhacviec.insight.service.BudgetFocusService;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static vn.botnhacviec.language.utils.SpendingText.DAY;
import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.insight.constants.InsightPatterns.*;

/** “Hôm nay tiêu được bao nhiêu”, “mua cái 500k được không”. */
@Service
public class DailyAllowanceHandlerImpl implements FeatureHandler {

    private static final String ASK_LIMIT = "ASK_LIMIT";
    private static final String INCLUDE = "include:";

    private final SpendingInsightService insights;
    private final MoneyAlertService alerts;
    private final BudgetService budgets;
    private final ExpenseReportRepository entries;
    private final FinanceFocusService finance;
    private final FeatureContextService contexts;
    private final VietnameseTimeParser parser;
    private final CryptoService crypto;
    private final BudgetFocusService focus;

    public DailyAllowanceHandlerImpl(SpendingInsightService insights, MoneyAlertService alerts, BudgetService budgets, ExpenseReportRepository entries,
                                     FinanceFocusService finance, FeatureContextService contexts, VietnameseTimeParser parser, CryptoService crypto,
                                     BudgetFocusService focus) {
        this.insights = insights;
        this.alerts = alerts;
        this.budgets = budgets;
        this.entries = entries;
        this.finance = finance;
        this.contexts = contexts;
        this.parser = parser;
        this.crypto = crypto;
        this.focus = focus;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.DAILY_ALLOWANCE;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (DAILY.matcher(said).matches() && !DAILY_UNTIL_END.matcher(said).matches()) return Optional.of(daily(message));
        if (MONTH_TOTAL.matcher(said).matches()) return MoneyWordsReader.first(message.text()).stream().mapToObj(this::setLimit).findFirst();
        var limit = CATEGORY_LIMIT.matcher(said);
        if (limit.matches()) {
            int named = limit.group(1) != null ? 1 : 2;
            var category = limit.group(named).split(" ").length <= BudgetConstants.MAX_NAME_WORDS ? ExpenseCategory.find(limit.group(named)) : null;
            var amount = MoneyWordsReader.first(message.text());
            if (category != null && amount.isPresent()) return Optional.of(limitFor(message.original(limit, named), category.name(), amount.getAsLong()));
        }
        if (OVER_LAST_MONTH.matcher(said).matches()) return Optional.of(lastMonth(message));
        // Vừa nói về hạn mức chung thì câu cụt cũng hiểu theo hạn mức đó
        String talking = focus.current(message);
        if (BudgetPatterns.ALL.equals(talking)) return more(message);
        if (talking != null && STILL_LEFT.matcher(said).matches()) return Optional.of(daily(message));
        // Vừa ghi một khoản chi xong thì đã đổi chuyện, nhưng các câu này chỉ có nghĩa khi có hạn mức
        boolean aboutLimit = STILL_LEFT.matcher(said).matches() || CAN_BUY.matcher(said).matches() || WHAT_IF.matcher(said).matches()
                || DAILY_CATEGORY.matcher(said).matches();
        return aboutLimit && insights.allowance(message.userId(), null, message.today()).isPresent() ? more(message) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var answer = context.at(ASK_LIMIT) ? limitAnswer(message) : Optional.<FeatureResult>empty();
        return answer.or(() -> more(message));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (!data.startsWith(INCLUDE)) return Optional.empty();
        alerts.excludeFromBudget(message.userId(), Long.parseLong(data.substring(INCLUDE.length())), false);
        return Optional.of(FeatureResult.of(InsightCodes.EXPENSE_INCLUDE).say(InsightMessages.INCLUDED));
    }

    // ------------------------------------------------------------------ mỗi ngày được bao nhiêu

    private FeatureResult daily(FeatureMessage message) {
        String said = message.folded();
        LocalDate today = message.today();
        String limit = focus.current(message);
        if (limit == null) limit = onlyLimit(message);
        if (limit != null && !BudgetPatterns.ALL.equals(limit)) return allowance(message, limit, today, "date", null).as(InsightCodes.BUDGET_QUERY);
        if (WEEKEND.matcher(said).matches()) return allowance(message, null, today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)), "range", "weekend");
        if (TOMORROW.matcher(said).matches()) return allowance(message, null, today.plusDays(1), "date", "tomorrow");
        return allowance(message, null, today, "date", TODAY_WORD.matcher(said).matches() ? "today" : null);
    }

    /** Chỉ đặt một hạn mức thì câu hỏi chung là hỏi về nó. */
    private String onlyLimit(FeatureMessage message) {
        var limits = budgets.limits(message.userId(), message.today());
        return limits.size() == 1 ? limits.getFirst().category() : null;
    }

    private FeatureResult allowance(FeatureMessage message, String category, LocalDate from, String field, String value) {
        var result = FeatureResult.of(InsightCodes.BUDGET_DAILY).with(field, value).with(ResultFields.CATEGORY, category);
        var found = insights.allowance(message.userId(), category, from);
        if (found.isEmpty() && category != null) {
            contexts.open(message.accountId(), kind());
            long spent = insights.total(message.userId(), category, message.today().withDayOfMonth(1), message.today().plusDays(1), List.of());
            return result.say(InsightMessages.DAILY_NO_CATEGORY.formatted(category, money(spent), category.toLowerCase(Locale.ROOT)));
        }
        if (found.isEmpty()) {
            contexts.open(message.accountId(), kind(), ASK_LIMIT, "");
            return result.say(InsightMessages.DAILY_NO_LIMIT);
        }
        contexts.open(message.accountId(), kind(), "", from.toString());
        var a = found.get();
        if (a.left() <= 0) return result.say(InsightMessages.DAILY_OVER.formatted(money(a.limit()), money(-a.left())));
        String text = InsightMessages.DAILY.formatted(category == null ? InsightMessages.MONTH
                : InsightMessages.CATEGORY.formatted(category), money(a.perDay()),
                from.equals(message.today()) ? "" : InsightMessages.FROM_DAY.formatted(DAY.format(from)), money(a.limit()),
                        money(a.spent()), money(a.left()), a.daysLeft());
        return result.say(a.unpaidBills() > 0 ? text + InsightMessages.DAILY_BILLS.formatted(money(a.unpaidBills())) : text);
    }

    private Optional<FeatureResult> more(FeatureMessage message) {
        String said = message.folded();
        if (TOMORROW.matcher(said).matches()) return Optional.of(allowance(message, null, message.today().plusDays(1), "date", "tomorrow"));
        if (STILL_LEFT.matcher(said).matches()) return Optional.of(allowance(message, null, message.today(), "date", "today"));
        if (WITH_BILLS.matcher(said).matches()) return help(message, InsightMessages.HELP_BILLS, "bills");
        if (CARRY_OVER.matcher(said).matches()) return help(message, InsightMessages.HELP_CARRY, "carry");
        if (WHY_SO_LOW.matcher(said).matches()) return explain(message);
        if (EXCLUDE_ENTRY.matcher(said).matches()) return Optional.of(exclude(message));
        var from = FROM_DAY.matcher(said);
        if (from.matches()) {
            var parsed = parser.parse(message.original(from, 1), message.now());
            if (parsed.eventAt() != null) return Optional.of(allowance(message, null, parsed.eventAt().toLocalDate(), "from",
                    parsed.eventAt().toLocalDate().toString()));
        }
        return check(message).or(() -> byCategory(message));
    }

    private Optional<FeatureResult> byCategory(FeatureMessage message) {
        var asked = DAILY_CATEGORY.matcher(message.folded());
        if (!asked.matches()) return Optional.empty();
        var category = ExpenseCategory.find(asked.group(1));
        if (category == null) return Optional.empty();
        return Optional.of(allowance(message, category.name(), message.today(), "date", null).with(ResultFields.CATEGORY, message.original(asked, 1)));
    }

    private Optional<FeatureResult> help(FeatureMessage message, String text, String topic) {
        contexts.open(message.accountId(), kind());
        return Optional.of(FeatureResult.of(InsightCodes.BUDGET_HELP).with(ResultFields.TOPIC, topic).say(text));
    }

    private Optional<FeatureResult> explain(FeatureMessage message) {
        return insights.allowance(message.userId(), null, message.today())
                .map(a -> FeatureResult.of(InsightCodes.BUDGET_EXPLAIN).say(InsightMessages.EXPLAIN.formatted(
                money(a.limit() - a.spent()), a.unpaidBills() > 0 ? InsightMessages.EXPLAIN_BILLS.formatted(money(a.unpaidBills())) : "", a.daysLeft())));
    }

    /** “mua cái 2tr được không”, “nếu tiêu 500k hôm nay thì mỗi ngày còn bao nhiêu”. Chỉ tính thử. */
    private Optional<FeatureResult> check(FeatureMessage message) {
        boolean buy = CAN_BUY.matcher(message.folded()).matches();
        if (!buy && !WHAT_IF.matcher(message.folded()).matches()) return Optional.empty();
        var amount = MoneyWordsReader.first(message.text());
        var found = insights.allowance(message.userId(), null, message.today());
        if (amount.isEmpty() || found.isEmpty()) return Optional.empty();
        contexts.open(message.accountId(), kind());
        Allowance a = found.get();
        long left = a.left() - amount.getAsLong();
        var after = new Allowance(a.category(), a.limit(), a.spent() + amount.getAsLong(), a.unpaidBills(), a.daysLeft());
        String text = left < 0 ? InsightMessages.CHECK_OVER.formatted(money(amount.getAsLong()), money(-left))
                : (buy ? InsightMessages.CHECK_OK : InsightMessages.WHAT_IF).formatted(money(amount.getAsLong()), money(after.perDay()));
        return Optional.of(FeatureResult.of(buy ? InsightCodes.BUDGET_CHECK : InsightCodes.BUDGET_WHAT_IF)
                .with(ResultFields.AMOUNT, amount.getAsLong()).say(text));
    }

    // ------------------------------------------------------------------ chưa có hạn mức

    private Optional<FeatureResult> limitAnswer(FeatureMessage message) {
        String said = message.folded();
        if (ONLY_CATEGORY.matcher(said).matches()) return Optional.of(FeatureResult.ask(InsightMessages.ASK_CATEGORY_LIMIT));
        if (NOT_NOW.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(InsightCodes.NONE).say(InsightMessages.KEEP_NONE));
        }
        if (LAST_MONTH.matcher(said).matches()) return Optional.of(likeLastMonth(message));
        if (SUGGEST.matcher(said).matches()) return Optional.of(suggest(message));
        if (WEEKLY_PERIOD.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.BUDGET_SET)
                .with(ResultFields.PERIOD, "week").say(InsightMessages.PERIOD_NOTE));
        var payDay = PAY_DAY.matcher(said);
        if (payDay.matches()) return Optional.of(FeatureResult.of(InsightCodes.BUDGET_SET).with(ResultFields.START_DAY, payDay.group(1))
                .say(InsightMessages.PERIOD_NOTE));
        var amount = MoneyWordsReader.only(MONTHLY_AMOUNT.matcher(message.text()).replaceAll(""));
        return amount.isPresent() ? Optional.of(setLimit(amount.getAsLong())) : Optional.empty();
    }

    private FeatureResult setLimit(long amount) {
        return FeatureResult.of(InsightCodes.BUDGET_SET).with(ResultFields.CATEGORY, "all").with(ResultFields.AMOUNT, amount)
                .run(InsightMessages.TOTAL_COMMAND.formatted(amount));
    }

    private static FeatureResult limitFor(String named, String category, long amount) {
        return FeatureResult.of(InsightCodes.BUDGET_SET).with(ResultFields.CATEGORY, named).with(ResultFields.AMOUNT, amount)
                .run(InsightMessages.RAISE_COMMAND.formatted(category, amount));
    }

    private FeatureResult likeLastMonth(FeatureMessage message) {
        LocalDate first = message.today().withDayOfMonth(1);
        long total = insights.totalsByCategory(message.userId(), first.minusMonths(1), first, List.of()).values().stream().mapToLong(Long::longValue).sum();
        var result = FeatureResult.of(InsightCodes.BUDGET_SET).with(ResultFields.FROM, "last_month");
        return total <= 0 ? result.say(InsightMessages.LAST_MONTH_NONE) : result.run(InsightMessages.TOTAL_COMMAND.formatted(total));
    }

    private FeatureResult suggest(FeatureMessage message) {
        long usual = insights.usualMonth(message.userId(), message.today());
        return FeatureResult.of(InsightCodes.BUDGET_SUGGEST)
                .say(usual <= 0 ? InsightMessages.SUGGEST_NONE
                : InsightMessages.SUGGEST.formatted(money(usual), money(usual), money(usual)));
    }

    // ------------------------------------------------------------------ bỏ khoản ra khỏi hạn mức

    private FeatureResult exclude(FeatureMessage message) {
        LocalDate first = message.today().withDayOfMonth(1);
        var rows = entries.findReportRows(message.userId(), false, null, first, first.plusMonths(1));
        long last = finance.entryFocus(message.userId(), message.accountId());
        var chosen = rows.stream().filter(r -> r.id() == last).findFirst().or(() -> rows.stream().max(Comparator.comparingLong(ExpenseRow::amount)));
        if (chosen.isEmpty()) return FeatureResult.ask(InsightMessages.EXCLUDE_NONE);
        alerts.excludeFromBudget(message.userId(), chosen.get().id(), true);
        contexts.open(message.accountId(), kind());
        return FeatureResult.of(InsightCodes.EXPENSE_EXCLUDE).with(ResultFields.ITEM, crypto.decryptText(chosen.get().label()))
                .say(InsightMessages.EXCLUDED.formatted(crypto.decryptText(chosen.get().label()), money(chosen.get().amount())),
                        List.of(List.of(new OutgoingMessage.Button(InsightMessages.EXCLUDE_UNDO, "f:" + kind().key() + ":" + INCLUDE + chosen.get().id()))));
    }

    private FeatureResult lastMonth(FeatureMessage message) {
        var limits = budgets.limits(message.userId(), message.today().withDayOfMonth(1).minusMonths(1));
        var result = FeatureResult.of(InsightCodes.REPORT_BUDGET).with(ResultFields.MONTH, "previous");
        if (limits.isEmpty()) return result.say(InsightMessages.LAST_MONTH_NO_LIMIT);
        var lines = new StringBuilder();
        for (var l : limits) lines.append(InsightMessages.LAST_MONTH_LINE.formatted(l.category(), money(l.spent()), money(l.amount()),
                (l.spent() > l.amount() ? InsightMessages.OVER_BY : InsightMessages.UNDER_BY).formatted(money(Math.abs(l.amount() - l.spent())))));
        return result.say(InsightMessages.LAST_MONTH_OVER.formatted(lines));
    }
}
