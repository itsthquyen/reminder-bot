package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.IntentBoundary;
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
import vn.botnhacviec.insight.dto.Period;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.insight.constants.InsightPatterns.*;

/** Chi cao bất thường và so sánh với tháng trước. */
@Service
public class UnusualSpendingHandlerImpl implements FeatureHandler {

    private static final String SETTING = "SETTING";
    private static final String COMPARING = "COMPARING";

    private final MoneyAlertService alerts;
    private final SpendingInsightService insights;
    private final FeatureContextService contexts;
    private final ConversationMemoryService memory;
    private final ExpenseEntryService book;

    public UnusualSpendingHandlerImpl(MoneyAlertService alerts, SpendingInsightService insights, FeatureContextService contexts,
            ConversationMemoryService memory, ExpenseEntryService book) {
        this.alerts = alerts;
        this.insights = insights;
        this.contexts = contexts;
        this.memory = memory;
        this.book = book;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.UNUSUAL_SPENDING;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (UNUSUAL_ON.matcher(said).matches()) return Optional.of(set(message, s -> s.setUnusual(true), null).with(ResultFields.ON, true));
        if (UNUSUAL_OFF.matcher(said).matches()) return Optional.of(off(message));
        if (ANY_UNUSUAL.matcher(said).matches()) return Optional.of(any(message));
        if (COMPARE_TOP.matcher(said).matches()) return Optional.of(compare(message, null, Period.monthToDate(message.today(), 1), List.of())
                .with(ResultFields.FIELD, said.contains(InsightWords.TANG) ? "top_increase" : "top_decrease"));
        var topic = memory.topic(message.accountId());
        // Vừa xem báo cáo chi: phần báo cáo tự hiểu “so với tháng trước”, “còn đi lại”, đúng cả chuyến đi đang lọc
        boolean reading = topic != null && TopicKind.EXPENSE_REPORT.equals(topic.kind());
        if (COMPARE.matcher(said).matches() && !reading) return Optional.of(compare(message, null, Period.monthToDate(message.today(), 1),
                List.of()).with(ResultFields.WITH, "last_month"));
        var category = COMPARE_CATEGORY.matcher(said);
        if (category.matches() && ExpenseCategory.find(category.group(1)) != null)
            return Optional.of(compare(message, ExpenseCategory.find(category.group(1)).group(), Period.monthToDate(message.today(), 1), List.of()));
        if (CHART.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_CHART).say(InsightMessages.CHART));
        return reading && BEYOND_REPORT.matcher(said).matches() ? comparing(message, null) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(InsightConstants.ALERTED_STEP)) return alerted(message, context.value());
        if (context.at(SETTING)) return settings(message);
        return comparing(message, context.value().isEmpty() ? null : context.value());
    }

    // ------------------------------------------------------------------ vừa báo một nhóm

    private Optional<FeatureResult> alerted(FeatureMessage message, String category) {
        String said = message.folded();
        var stay = Optional.of(category);
        if (WHICH_ONES.matcher(said).matches()) return stay.map(c -> FeatureResult.of(InsightCodes.UNUSUAL_EXPLAIN)
                .with(ResultFields.CATEGORY, c).say(insights.largestOf(message.userId(), c, message.today())));
        if (HAS_REASON.matcher(said).matches()) return stay.map(c -> mute(message, InsightCodes.UNUSUAL_NOTE, c, InsightMessages.UNUSUAL_NOTED));
        if (IT_IS_FINE.matcher(said).matches()) return stay.map(c -> mute(message, InsightCodes.UNUSUAL_IGNORE, c, InsightMessages.UNUSUAL_OFF_CATEGORY));
        if (STOP_CATEGORY.matcher(said).matches()) return stay.map(c -> mute(message, InsightCodes.UNUSUAL_OFF, c, InsightMessages.UNUSUAL_OFF_CATEGORY));
        if (ACKNOWLEDGED.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.ACK).say(InsightMessages.NOTED));
        var limit = LIMIT_THIS.matcher(said);
        var amount = MoneyWordsReader.first(message.text());
        if (limit.matches() && amount.isPresent()) return Optional.of(FeatureResult.of(InsightCodes.BUDGET_SET)
                .with(ResultFields.CATEGORY, category).with(ResultFields.AMOUNT, amount.getAsLong())
                .run(InsightMessages.RAISE_COMMAND.formatted(category, amount.getAsLong())));
        if (EXCLUDE_ENTRY.matcher(said).matches()) return Optional.of(exclude(message, category));
        return entries(message, category).or(() -> comparing(message, category, true));
    }

    private Optional<FeatureResult> entries(FeatureMessage message, String category) {
        String said = message.folded();
        LocalDate today = message.today();
        LocalDate first = today.withDayOfMonth(1);
        if (SHOW_ENTRIES.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_CATEGORY)
                .with(ResultFields.CATEGORY, category).with(ResultFields.DETAIL, true)
                .say(insights.entriesSince(message.userId(), category, first, today)));
        if (THIS_WEEK_BETTER.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_CATEGORY)
                .with(ResultFields.CATEGORY, category).with(ResultFields.RANGE, "week")
                .say(insights.compare(message.userId(), category, Period.weekToDate(today), List.of())));
        if (REMIND_SAVING.matcher(said).matches()) return Optional.of(FeatureResult.command(InsightMessages.REMIND_COMMAND.formatted(category,
                first.plusMonths(1).getMonthValue(), first.plusMonths(1).getYear())));
        var largest = insights.largestSince(message.userId(), category, first, today);
        if (largest.isEmpty()) return Optional.empty();
        var wrong = WRONG_CATEGORY.matcher(said);
        if (!wrong.matches() || ExpenseCategory.find(wrong.group(2)) == null) return Optional.empty();
        return Optional.of(FeatureResult.of(InsightCodes.EXPENSE_CATEGORY).with(ResultFields.CATEGORY, message.original(wrong, 2))
                .say(book.tagEntry(message.userId(), largest.get().id(), ExpenseCategory.find(wrong.group(2)).group())));
    }

    private FeatureResult exclude(FeatureMessage message, String category) {
        var largest = insights.largestSince(message.userId(), category, message.today().withDayOfMonth(1), message.today());
        if (largest.isEmpty()) return FeatureResult.ask(InsightMessages.EXCLUDE_NONE);
        alerts.excludeFromBudget(message.userId(), largest.get().id(), true);
        return FeatureResult.of(InsightCodes.EXPENSE_EXCLUDE).say(InsightMessages.EXCLUDED_LARGEST.formatted(money(largest.get().amount())));
    }

    private FeatureResult mute(FeatureMessage message, String action, String category, String text) {
        alerts.muteUnusual(message.userId(), message.today(), category);
        return FeatureResult.of(action).with(ResultFields.CATEGORY, category).say(text.formatted(category));
    }

    // ------------------------------------------------------------------ lựa chọn

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        if (OFF.matcher(said).matches()) return Optional.of(off(message));
        if (UNUSUAL_STATUS.matcher(said).matches()) return Optional.of(status(message));
        if (UNUSUAL_NEW_USER.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.UNUSUAL_HELP).with(ResultFields.TOPIC, "history")
                .say(InsightMessages.UNUSUAL_HELP.formatted(InsightConstants.MIN_HISTORY_MONTHS)));
        if (UNUSUAL_NOW.matcher(said).matches()) return Optional.of(set(message, s -> s.setUnusualNow(true), InsightMessages.UNUSUAL_NOW)
                .with(ResultFields.WHEN, "immediately"));
        if (UNUSUAL_WEEKLY.matcher(said).matches()) return Optional.of(set(message, s -> s.setUnusualNow(false),
                InsightMessages.UNUSUAL_WEEKLY).with(ResultFields.WHEN, "weekly"));
        if (UNUSUAL_ONCE.matcher(said).matches()) return Optional.of(set(message, s -> { }, InsightMessages.UNUSUAL_ONCE).with(ResultFields.ONCE, true));
        return numbers(message).or(() -> lists(message));
    }

    private Optional<FeatureResult> numbers(FeatureMessage message) {
        Matcher times = UNUSUAL_TIMES.matcher(message.folded());
        if (times.matches()) {
            int percent = times.group(1) != null ? 150 : times.group(2) != null ? 200 : times.group(3) != null ? 300 : 100 + Integer.parseInt(times.group(4));
            return Optional.of(set(message, s -> s.setUnusualPercent(percent), null).with(ResultFields.PERCENT, percent));
        }
        var amount = MoneyWordsReader.first(message.text());
        if (UNUSUAL_MIN.matcher(message.folded()).matches() && amount.isPresent())
            return Optional.of(set(message, s -> s.setUnusualMin(amount.getAsLong()), null).with(ResultFields.MIN_AMOUNT, amount.getAsLong()));
        Matcher months = UNUSUAL_MONTHS.matcher(message.folded());
        if (!months.matches()) return Optional.empty();
        int count = Math.clamp(Integer.parseInt(months.group(1)), InsightConstants.MIN_HISTORY_MONTHS, InsightConstants.MAX_HISTORY_MONTHS);
        return Optional.of(set(message, s -> s.setUnusualMonths(count), InsightMessages.UNUSUAL_MONTHS_SET.formatted(count)).with(ResultFields.MONTHS, count));
    }

    private Optional<FeatureResult> lists(FeatureMessage message) {
        Matcher only = UNUSUAL_ONLY.matcher(message.folded());
        if (only.matches()) return Optional.of(watch(message, message.original(only, 1), List.of(), "category"));
        Matcher add = UNUSUAL_ADD.matcher(message.folded());
        if (add.matches()) return Optional.of(watch(message, message.original(add, 1), alerts.setting(message.userId()).getOnlyCategories(), "category_add"));
        Matcher exclude = UNUSUAL_EXCLUDE.matcher(message.folded());
        if (!exclude.matches()) return Optional.empty();
        var phrases = new ArrayList<>(alerts.setting(message.userId()).getExcluded());
        for (String part : PHRASE_SEPARATOR.split(message.original(exclude, 1))) {
            String phrase = MONEY_WORD.matcher(part.strip()).replaceFirst("");
            if (!phrase.isBlank() && !phrases.contains(phrase) && phrases.size() < InsightConstants.MAX_LIST) phrases.add(phrase);
        }
        return Optional.of(set(message, s -> s.setExcluded(phrases), InsightMessages.UNUSUAL_EXCLUDED.formatted(String.join(", ", phrases)))
                .with(ResultFields.EXCLUDE, String.join(",", phrases)));
    }

    private FeatureResult watch(FeatureMessage message, String named, List<String> already, String field) {
        var category = ExpenseCategory.find(ChatLanguage.fold(named));
        if (category == null) return FeatureResult.ask(InsightMessages.UNKNOWN_CATEGORY.formatted(named, String.join(", ", ExpenseCategory.GROUPS)));
        var names = new ArrayList<>(already);
        if (!names.contains(category.group())) names.add(category.group());
        return set(message, s -> s.setOnlyCategories(names), InsightMessages.UNUSUAL_ONLY.formatted(String.join(", ", names))).with(field, named);
    }

    /** text null thì báo lại mức đang dùng. */
    private FeatureResult set(FeatureMessage message, Consumer<MoneyAlertSetting> change, String text) {
        var setting = alerts.change(message.userId(), change);
        contexts.open(message.accountId(), kind(), SETTING, "");
        return FeatureResult.of(InsightCodes.UNUSUAL_SET).say(text != null ? text
                : InsightMessages.UNUSUAL_ON.formatted(times(setting), setting.getUnusualMonths(), money(setting.getUnusualMin())));
    }

    private FeatureResult off(FeatureMessage message) {
        alerts.change(message.userId(), s -> s.setUnusual(false));
        return FeatureResult.of(InsightCodes.UNUSUAL_OFF).say(InsightMessages.UNUSUAL_OFF);
    }

    private FeatureResult status(FeatureMessage message) {
        var setting = alerts.setting(message.userId());
        return FeatureResult.of(InsightCodes.UNUSUAL_STATUS).say(setting.isUnusual()
                ? InsightMessages.UNUSUAL_STATUS_ON.formatted(times(setting), money(setting.getUnusualMin())) : InsightMessages.UNUSUAL_STATUS_OFF);
    }

    private static String times(MoneyAlertSetting setting) {
        return InsightMessages.TIMES.formatted(BigDecimal.valueOf(setting.getUnusualPercent(), 2).stripTrailingZeros().toPlainString().replace('.', ','));
    }

    private FeatureResult any(FeatureMessage message) {
        var found = insights.unusual(message.userId(), message.today());
        if (found.isEmpty()) return FeatureResult.of(InsightCodes.UNUSUAL_QUERY).say(InsightMessages.UNUSUAL_NOTHING);
        contexts.open(message.accountId(), kind(), InsightConstants.ALERTED_STEP, found.getFirst().category());
        return FeatureResult.of(InsightCodes.UNUSUAL_QUERY)
                .say(found.stream().map(u -> InsightMessages.UNUSUAL_FOUND.formatted(u.category(), money(u.amount()), money(u.usual())))
                .collect(Collectors.joining("\n")));
    }

    // ------------------------------------------------------------------ so sánh

    private Optional<FeatureResult> comparing(FeatureMessage message, String category) {
        return comparing(message, category, false);
    }

    private Optional<FeatureResult> comparing(FeatureMessage message, String category, boolean alerting) {
        String said = message.folded();
        LocalDate today = message.today();
        if (COMPARE.matcher(said).matches()) return Optional.of(compare(message, category, Period.monthToDate(today, 1), List.of())
                .with(ResultFields.WITH, "last_month"));
        if (COMPARE_LAST_YEAR.matcher(said).matches()) return Optional.of(compare(message, category, Period.monthToDate(today, 12),
                List.of()).with(ResultFields.WITH, "last_year"));
        if (COMPARE_WEEK.matcher(said).matches()) return Optional.of(compare(message, category, Period.weekToDate(today), List.of())
                .with(ResultFields.BY, "week"));
        Matcher without = COMPARE_WITHOUT.matcher(said);
        if (without.matches()) return Optional.of(compare(message, category, Period.monthToDate(today, 1),
                List.of(message.original(without, 1))).with(ResultFields.EXCLUDE, message.original(without, 1)));
        if (MONTHLY_AVERAGE.matcher(said).matches()) return Optional.of(average(message));
        if(IntentBoundary.DAY_PEAK.matcher(said).matches())
            return Optional.of(FeatureResult.of(InsightCodes.REPORT_LARGEST).with(ResultFields.BY,"day").say(insights.largestDay(message.userId(),today)));
        if (LARGEST_MONTH.matcher(said).matches()) return Optional.of(FeatureResult.of(InsightCodes.REPORT_LARGEST)
                .with(ResultFields.BY, "month").say(insights.largestMonth(message.userId(), today)));
        Matcher other = OTHER_CATEGORY.matcher(said);
        if (!other.matches() || ExpenseCategory.find(other.group(1)) == null) return Optional.empty();
        if (!alerting) {
            contexts.open(message.accountId(), kind(), COMPARING, "");
            return Optional.of(FeatureResult.of(InsightCodes.REPORT_CATEGORY).with(ResultFields.CATEGORY, message.original(other, 1))
                    .say(insights.entriesSince(message.userId(), ExpenseCategory.find(other.group(1)).group(), today.withDayOfMonth(1), today)));
        }
        return Optional.of(compare(message, ExpenseCategory.find(other.group(1)).group(), Period.monthToDate(today, 1), List.of())
                .with(ResultFields.CATEGORY, message.original(other, 1)));
    }

    private FeatureResult average(FeatureMessage message) {
        long usual = insights.usualMonth(message.userId(), message.today());
        contexts.open(message.accountId(), kind(), COMPARING, "");
        return FeatureResult.of(InsightCodes.REPORT_AVERAGE).with(ResultFields.RANGE, "month")
                .say(usual == 0 ? InsightMessages.AVERAGE_NONE : InsightMessages.AVERAGE.formatted(money(usual)));
    }

    private FeatureResult compare(FeatureMessage message, String category, Period period, List<String> excluded) {
        contexts.open(message.accountId(), kind(), COMPARING, category == null ? "" : category);
        var result = FeatureResult.of(InsightCodes.REPORT_COMPARE).with(ResultFields.CATEGORY, category);
        return category == null ? result.say(insights.compareTable(message.userId(), period, excluded))
                : result.say(insights.compare(message.userId(), category, period, excluded));
    }
}
