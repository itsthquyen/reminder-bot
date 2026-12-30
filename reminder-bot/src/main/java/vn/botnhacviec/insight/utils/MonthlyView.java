package vn.botnhacviec.insight.utils;

import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.constants.InsightMessages;
import vn.botnhacviec.insight.constants.MonthlyReportConstants;
import vn.botnhacviec.insight.constants.MonthlyReportMessages;
import vn.botnhacviec.language.utils.SpendingText;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static vn.botnhacviec.language.utils.SpendingText.money;

/**
 * Trình bày tổng kết của một tháng.
 *
 * @param running tháng đang chạy, so với cùng số ngày của tháng trước
 * @param now     chi theo nhóm trong tháng
 * @param then    chi theo nhóm trong khoảng để so
 */
public record MonthlyView(YearMonth month, boolean running, Map<String, Long> now, Map<String, Long> then, long income) {

    /** Một nhóm tăng hoặc giảm bao nhiêu so với khoảng trước. */
    private record Change(String category, long before, long delta) {
    }

    public OutgoingMessage message(String largest, List<BudgetLimit> limits, String hint, Button button) {
        long expense = sum(now);
        var text = new StringBuilder((running ? MonthlyReportMessages.TITLE_RUNNING : MonthlyReportMessages.TITLE).formatted(month.getMonthValue()));
        text.append(MonthlyReportMessages.EXPENSE.formatted(money(expense)));
        if (!then.isEmpty()) text.append(compared(expense - sum(then)));
        if (income > 0) text.append((income >= expense ? MonthlyReportMessages.INCOME : MonthlyReportMessages.INCOME_SHORT)
                .formatted(money(income), money(Math.abs(income - expense))));
        String top = byAmount().limit(MonthlyReportConstants.TOP_COUNT).map(e -> amountOf(e.getKey(), e.getValue())).collect(Collectors.joining(", "));
        if (!top.isEmpty()) text.append(MonthlyReportMessages.TOP.formatted(top));
        text.append(changes()).append(largest).append(over(limits)).append(hint);
        List<List<Button>> buttons = new ArrayList<>();
        if (button != null) buttons.add(List.of(button));
        buttons.add(List.of(new Button(InsightMessages.OPEN_FINANCE, Button.WEB + InsightConstants.FINANCE_PAGE)));
        var message = new OutgoingMessage(text.toString(), buttons);
        return then.isEmpty() || running ? message : message.withTable(table());
    }

    private Stream<Map.Entry<String, Long>> byAmount() {
        return now.entrySet().stream().filter(e -> e.getValue() > 0).sorted(Map.Entry.<String, Long>comparingByValue().reversed());
    }

    private String compared(long delta) {
        String with = (running ? MonthlyReportMessages.SAME_DAYS : MonthlyReportMessages.MONTH).formatted(month.minusMonths(1).getMonthValue());
        if (delta == 0) return MonthlyReportMessages.SAME.formatted(with);
        return (delta > 0 ? MonthlyReportMessages.MORE : MonthlyReportMessages.LESS).formatted(with, money(Math.abs(delta)));
    }

    /** Chỉ nói nhóm tăng đáng kể so với chính nó, và một nhóm giảm nhiều nhất. */
    private String changes() {
        if (then.isEmpty()) return "";
        var names = new TreeSet<>(now.keySet());
        names.addAll(then.keySet());
        var all = names.stream().map(n -> new Change(n, then.getOrDefault(n, 0L), now.getOrDefault(n, 0L) - then.getOrDefault(n, 0L))).toList();
        String up = all.stream().filter(c -> c.delta() >= MonthlyReportConstants.MIN_CHANGE
                        && (c.before() + c.delta()) * InsightConstants.FULL_PERCENT >= c.before() * MonthlyReportConstants.MIN_CHANGE_PERCENT)
                .sorted(Comparator.comparingLong(Change::delta).reversed()).limit(MonthlyReportConstants.RISING_COUNT)
                .map(c -> MonthlyReportMessages.CHANGE.formatted(c.category(), MonthlyReportMessages.PLUS, money(c.delta()))).collect(Collectors.joining(", "));
        String down = all.stream().filter(c -> -c.delta() >= MonthlyReportConstants.MIN_CHANGE).min(Comparator.comparingLong(Change::delta))
                .map(c -> MonthlyReportMessages.CHANGE.formatted(c.category(), MonthlyReportMessages.MINUS, money(-c.delta()))).orElse("");
        return (up.isEmpty() ? "" : MonthlyReportMessages.RISING.formatted(up)) + (down.isEmpty() ? "" : MonthlyReportMessages.FALLING.formatted(down));
    }

    private static String over(List<BudgetLimit> limits) {
        String names = limits.stream().filter(l -> l.spent() > l.amount()).map(l -> amountOf(l.category(), l.spent() - l.amount()))
                .collect(Collectors.joining(", "));
        return names.isEmpty() ? "" : MonthlyReportMessages.OVER.formatted(names);
    }

    private OutgoingMessage.Table table() {
        var rows = byAmount().limit(MonthlyReportConstants.TABLE_ROWS)
                .map(e -> List.of(e.getKey(), money(e.getValue()), money(then.getOrDefault(e.getKey(), 0L)))).toList();
        return new OutgoingMessage.Table(List.of(MonthlyReportMessages.HEADER, MonthlyReportMessages.HEADER_MONTH.formatted(month.getMonthValue()),
                MonthlyReportMessages.HEADER_MONTH.formatted(month.minusMonths(1).getMonthValue())), rows);
    }

    private static long sum(Map<String, Long> totals) {
        return totals.values().stream().mapToLong(Long::longValue).sum();
    }

    public static String amountOf(String name, long amount) {
        return MonthlyReportMessages.AMOUNT_OF.formatted(name, money(amount));
    }

    public static String largest(String label, long amount, LocalDate day) {
        return MonthlyReportMessages.LARGEST.formatted(label, money(amount), SpendingText.DAY.format(day));
    }

    public static Button keepButton() {
        return WeeklyButtons.button(MonthlyReportMessages.KEEP_BUTTON, MonthlyReportConstants.KEEP_LIMITS);
    }

    private static long rounded(long usual) {
        return Math.max(MonthlyReportConstants.ROUND_TO, usual / MonthlyReportConstants.ROUND_TO * MonthlyReportConstants.ROUND_TO);
    }

    public static String suggestion(long usual) {
        return MonthlyReportMessages.SUGGEST_HINT.formatted(money(rounded(usual)));
    }

    public static Button suggestButton(long usual) {
        return WeeklyButtons.button(MonthlyReportMessages.SUGGEST_BUTTON.formatted(money(rounded(usual))), MonthlyReportConstants.SUGGEST + rounded(usual));
    }
}
