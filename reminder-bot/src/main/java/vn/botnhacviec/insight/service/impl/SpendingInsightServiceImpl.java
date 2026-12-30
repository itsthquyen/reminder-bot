package vn.botnhacviec.insight.service.impl;

import vn.botnhacviec.channel.OutgoingMessage;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.domain.MoneyAlertSetting;
import vn.botnhacviec.insight.dto.Allowance;
import vn.botnhacviec.insight.dto.Period;
import vn.botnhacviec.insight.dto.UnusualSpending;
import vn.botnhacviec.insight.repository.MoneyAlertSettingRepository;
import vn.botnhacviec.insight.repository.SpendingAlertRepository;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.SpendingText;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
@Transactional(readOnly = true)
public class SpendingInsightServiceImpl implements SpendingInsightService {

    private final ExpenseReportRepository entries;
    private final BudgetService budgets;
    private final PersonalItemService items;
    private final DebtLedgerService debts;
    private final MoneyAlertSettingRepository settings;
    private final SpendingAlertRepository alerts;
    private final CryptoService crypto;

    public SpendingInsightServiceImpl(ExpenseReportRepository entries, BudgetService budgets, PersonalItemService items,
                                      DebtLedgerService debts, MoneyAlertSettingRepository settings, SpendingAlertRepository alerts, CryptoService crypto) {
        this.entries = entries;
        this.budgets = budgets;
        this.items = items;
        this.debts = debts;
        this.settings = settings;
        this.alerts = alerts;
        this.crypto = crypto;
    }

    @Override
    public Map<String, Long> totalsByCategory(long userId, LocalDate from, LocalDate until, List<String> excluded) {
        var totals = new HashMap<String, Long>();
        for (var row : rows(userId, null, from, until, excluded)) totals.merge(category(row).group(), row.amount(), Long::sum);
        return totals;
    }

    @Override
    public long total(long userId, String category, LocalDate from, LocalDate until, List<String> excluded) {
        return rows(userId, category, from, until, excluded).stream().mapToLong(ExpenseRow::amount).sum();
    }

    private ExpenseCategory category(ExpenseRow row) {
        return ExpenseCategory.classify(crypto.decryptText(row.label()), row.category());
    }

    @Override
    public Optional<Allowance> allowance(long userId, String category, LocalDate from) {
        String wanted = category == null ? BudgetPatterns.ALL : category;
        int days = from.lengthOfMonth() - from.getDayOfMonth() + 1;
        return budgets.limits(userId, from).stream().filter(l -> l.category().equals(wanted)).findFirst()
                .map(l -> new Allowance(l.category(), l.amount(), l.spent(), category == null ? unpaidBills(userId) : 0, days));
    }

    private long unpaidBills(long userId) {
        return items.view(userId).items().stream().filter(i -> i.kind().equals(PersonalItemKind.BILL) && !i.logged()).mapToLong(PersonalItemView::amount).sum();
    }

    @Override
    public long usualMonth(long userId, LocalDate today) {
        LocalDate first = today.withDayOfMonth(1);
        long sum = 0;
        int months = 0;
        for (int back = 1; back <= InsightConstants.HISTORY_MONTHS; back++) {
            long total = totalsByCategory(userId, first.minusMonths(back), first.minusMonths(back - 1L), List.of()).values().stream()
                    .mapToLong(Long::longValue).sum();
            if (total <= 0) continue;
            sum += total;
            months++;
        }
        return months == 0 ? 0 : sum / months;
    }

    @Override
    public List<UnusualSpending> unusual(long userId, LocalDate today) {
        var setting = settings.findById(userId).orElseGet(() -> new MoneyAlertSetting(userId));
        if (!setting.isUnusual()) return List.of();
        var history = new ArrayList<Map<String, Long>>();
        for (int back = 1; back <= setting.getUnusualMonths(); back++) {
            var period = Period.monthToDate(today, back);
            var month = totalsByCategory(userId, period.previousFrom(), period.previousUntil(), setting.getExcluded());
            if (!month.isEmpty()) history.add(month);
        }
        if (history.size() < InsightConstants.MIN_HISTORY_MONTHS) return List.of();
        LocalDate first = today.withDayOfMonth(1);
        var muted = alerts.findMutedUnusual(userId, first);
        var only = setting.getOnlyCategories();
        var out = new ArrayList<UnusualSpending>();
        totalsByCategory(userId, first, today.plusDays(1), setting.getExcluded()).forEach((category, amount) -> {
            if (muted.contains(category) || !only.isEmpty() && !only.contains(category)) return;
            long usual = history.stream().mapToLong(m -> m.getOrDefault(category, 0L)).sum() / history.size();
            if (amount - usual >= setting.getUnusualMin()
                    && amount * 100 >= usual * setting.getUnusualPercent()) out.add(new UnusualSpending(category, amount, usual));
        });
        out.sort(Comparator.comparingLong((UnusualSpending u) -> u.amount() - u.usual()).reversed());
        return out;
    }

    @Override
    public String largestOf(long userId, String category, LocalDate today) {
        return InsightMessages.UNUSUAL_EXPLAIN.formatted(category,
                entries.findReportRows(userId, false, null, today.withDayOfMonth(1), today.plusDays(1)).stream()
                .filter(r -> isIn(r, category)).sorted(Comparator.comparingLong(ExpenseRow::amount).reversed()).limit(InsightConstants.TOP_CATEGORIES)
                .map(this::line)
                .collect(Collectors.joining()));
    }

    private List<ExpenseRow> rows(long userId, String category, LocalDate from, LocalDate until, List<String> excluded) {
        var phrases = excluded.stream().map(ChatLanguage::fold).toList();
        return entries.findReportRows(userId, false, null, from, until).stream().filter(r -> isIn(r, category))
                .filter(r -> phrases.stream().noneMatch(ChatLanguage.fold(crypto.decryptText(r.label()))::contains)).toList();
    }

    private boolean isIn(ExpenseRow row, String name) {
        if (name == null || BudgetPatterns.ALL.equals(name)) return true;
        var category = category(row);
        return category.group().equals(name) || category.detail().equals(name);
    }

    private static String nameOf(String category) {
        return category == null || BudgetPatterns.ALL.equals(category) ? InsightMessages.COMPARE_ALL : category;
    }

    @Override
    public String entriesSince(long userId, String category, LocalDate from, LocalDate today) {
        var rows = rows(userId, category, from, today.plusDays(1), List.of());
        if (rows.isEmpty()) return InsightMessages.ENTRIES_NONE.formatted(nameOf(category), SpendingText.DAY.format(from));
        return InsightMessages.ENTRIES.formatted(nameOf(category), SpendingText.DAY.format(from),
                money(rows.stream().mapToLong(ExpenseRow::amount).sum()), rows.size(),
                rows.stream().limit(InsightConstants.MAX_LISTED_ENTRIES).map(this::line).collect(Collectors.joining()));
    }

    private String line(ExpenseRow row) {
        return InsightMessages.UNUSUAL_LINE.formatted(crypto.decryptText(row.label()), money(row.amount()), SpendingText.DAY.format(row.day()));
    }

    @Override
    public Optional<ExpenseRow> largestSince(long userId, String category, LocalDate from, LocalDate today) {
        return rows(userId, category, from, today.plusDays(1), List.of()).stream().max(Comparator.comparingLong(ExpenseRow::amount));
    }

    @Override
    public String describeLargest(long userId, String category, LocalDate from, LocalDate today) {
        return largestSince(userId, category, from, today)
                .map(r -> InsightMessages.LARGEST_ENTRY.formatted(SpendingText.DAY.format(from), crypto.decryptText(r.label()),
                money(r.amount()), SpendingText.DAY.format(r.day()))).orElseGet(() -> InsightMessages.LARGEST_NONE.formatted(SpendingText.DAY.format(from)));
    }

    @Override
    public String largestDay(long userId, LocalDate today) {
        var days=new java.util.TreeMap<LocalDate,Long>();
        rows(userId,null,today.withDayOfMonth(1),today.plusDays(1),List.of()).forEach(r->days.merge(r.day(),r.amount(),Long::sum));
        return days.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(e->InsightMessages.LARGEST_DAY.formatted(SpendingText.DAY.format(e.getKey()),money(e.getValue())))
                .orElse(InsightMessages.NO_DAYS);
    }

    @Override
    public String largestMonth(long userId, LocalDate today) {
        var months = new HashMap<Integer, Long>();
        rows(userId, null, today.withDayOfYear(1), today.plusDays(1), List.of()).forEach(r -> months.merge(r.day().getMonthValue(), r.amount(), Long::sum));
        return months.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> InsightMessages.LARGEST_MONTH.formatted(e.getKey(), money(e.getValue())))
                .orElse(InsightMessages.LARGEST_MONTH_NONE);
    }

    @Override
    public String weeklyReport(long userId, LocalDate anyDay, boolean brief) {
        LocalDate monday = anyDay.with(DayOfWeek.MONDAY);
        LocalDate next = monday.plusDays(7);
        var rows = entries.findReportRows(userId, null, null, monday, next);
        var out = new StringBuilder(InsightMessages.WEEKLY_TITLE.formatted(SpendingText.DAY.format(monday), SpendingText.DAY.format(next.minusDays(1))));
        long expense = rows.stream().filter(r -> !r.income()).mapToLong(ExpenseRow::amount).sum();
        long income = rows.stream().filter(ExpenseRow::income).mapToLong(ExpenseRow::amount).sum();
        if (rows.isEmpty()) out.append(InsightMessages.WEEKLY_EMPTY);
        else out.append(InsightMessages.WEEKLY_EXPENSE.formatted(money(expense)))
                .append(difference(expense - sum(totalsByCategory(userId, monday.minusDays(7), monday, List.of()))));
        if (income > 0) out.append(InsightMessages.WEEKLY_INCOME.formatted(money(income)));
        if (brief) return out.toString();
        var top = totalsByCategory(userId, monday, next, List.of()).entrySet().stream().filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(InsightConstants.TOP_CATEGORIES).map(e -> InsightMessages.AMOUNT_OF.formatted(e.getKey(), money(e.getValue()))).toList();
        if (!top.isEmpty()) out.append(InsightMessages.WEEKLY_TOP.formatted(String.join(", ", top)));
        rows.stream().filter(r -> !r.income()).max(Comparator.comparingLong(ExpenseRow::amount))
                .ifPresent(r -> out.append(InsightMessages.WEEKLY_LARGEST.formatted(crypto.decryptText(r.label()), money(r.amount()))));
        unusual(userId, anyDay).stream().limit(1).forEach(u ->
                out.append(InsightMessages.WEEKLY_UNUSUAL.formatted(u.category(), money(u.amount()), money(u.usual()))));
        appendComing(userId, anyDay, out);
        return out.toString();
    }

    /** Hóa đơn sắp tới hạn và nợ chưa thu. */
    private void appendComing(long userId, LocalDate today, StringBuilder out) {
        var bills = items.view(userId).items().stream()
                .filter(i -> i.kind().equals(PersonalItemKind.BILL) && !i.logged() && i.due() != null
                && !i.due().isAfter(today.plusDays(7)))
                .map(i -> InsightMessages.AMOUNT_OF.formatted(i.title(), money(i.amount()))).toList();
        if (!bills.isEmpty()) out.append(InsightMessages.WEEKLY_BILLS.formatted(String.join(", ", bills)));
        var owed = debts.side(userId, true).stream().filter(d -> d.amount() > 0).toList();
        if (!owed.isEmpty()) out.append(InsightMessages.WEEKLY_DEBTS.formatted(money(owed.stream().mapToLong(DebtView::amount).sum()), owed.size()));
    }

    private static String difference(long more) {
        if (more == 0) return InsightMessages.WEEKLY_SAME;
        return more > 0 ? InsightMessages.WEEKLY_MORE.formatted(money(more)) : InsightMessages.WEEKLY_LESS.formatted(money(-more));
    }

    @Override
    public String compare(long userId, String category, Period period, List<String> excluded) {
        var now = totalsByCategory(userId, period.from(), period.until(), excluded);
        var then = totalsByCategory(userId, period.previousFrom(), period.previousUntil(), excluded);
        long current = total(userId, category, period.from(), period.until(), excluded);
        long previous = total(userId, category, period.previousFrom(), period.previousUntil(), excluded);
        String change = current == previous ? InsightMessages.COMPARE_SAME
                : (current > previous ? InsightMessages.COMPARE_MORE : InsightMessages.COMPARE_LESS).formatted(money(Math.abs(current - previous)));
        var out = new StringBuilder(InsightMessages.COMPARE.formatted(category == null ? InsightMessages.COMPARE_ALL
                : category, SpendingText.DAY.format(period.from()),
                money(current), SpendingText.DAY.format(period.previousFrom()),
                        SpendingText.DAY.format(period.previousUntil().minusDays(1)), money(previous), change));
        if (category != null) return out.toString();
        var changes = new HashMap<>(now);
        then.forEach((k, v) -> changes.merge(k, -v, Long::sum));
        changes.entrySet().stream().filter(e -> e.getValue() > 0).max(Map.Entry.comparingByValue())
                .ifPresent(e -> out.append(InsightMessages.COMPARE_TOP.formatted(e.getKey(), money(e.getValue()))));
        changes.entrySet().stream().filter(e -> e.getValue() < 0).min(Map.Entry.comparingByValue())
                .ifPresent(e -> out.append(InsightMessages.COMPARE_DROP.formatted(e.getKey(), money(-e.getValue()))));
        return out.toString();
    }

    @Override
    public OutgoingMessage compareTable(long userId, Period period, List<String> excluded) {
        var now = totalsByCategory(userId, period.from(), period.until(), excluded);
        var then = totalsByCategory(userId, period.previousFrom(), period.previousUntil(), excluded);
        var names = new TreeSet<>(now.keySet());
        names.addAll(then.keySet());
        var rows = names.stream().sorted(Comparator.comparingLong((String n) -> -now.getOrDefault(n, 0L)))
                .map(n -> List.of(n, money(now.getOrDefault(n, 0L)), money(then.getOrDefault(n, 0L)))).toList();
        var message = new OutgoingMessage(compare(userId, null, period, excluded),
                List.of(List.of(new OutgoingMessage.Button(InsightMessages.OPEN_FINANCE, OutgoingMessage.Button.WEB + InsightConstants.FINANCE_PAGE))));
        return rows.isEmpty() ? message : message.withTable(new OutgoingMessage.Table(InsightMessages.COMPARE_HEADER, rows));
    }

    private static long sum(Map<String, Long> totals) {
        return totals.values().stream().mapToLong(Long::longValue).sum();
    }
}
