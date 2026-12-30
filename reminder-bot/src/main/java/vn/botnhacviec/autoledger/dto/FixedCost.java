package vn.botnhacviec.autoledger.dto;

import java.time.LocalDate;

/**
 * Một khoản trả đều hằng tháng.
 *
 * @param day  ngày trong tháng; tháng ngắn hơn thì là ngày cuối tháng
 * @param paid kỳ gần nhất đã có khoản trong sổ, null là chưa có
 * @param plan phần tự ghi, null nếu chỉ nhắc
 */
public record FixedCost(long itemId, long userId, String title, long amount, int day, LocalDate paid, FixedPlan plan) {

    public boolean auto() {
        return plan != null;
    }

    /** Kỳ này đã có trong sổ, hoặc đã bảo bỏ qua. */
    public boolean doneIn(LocalDate period) {
        return paid != null && !paid.isBefore(period) || plan != null && plan.done() != null && !plan.done().isBefore(period);
    }

    /** Kỳ sắp tới: tháng này nếu chưa xong, không thì tháng sau. */
    public LocalDate nextPeriod(LocalDate today) {
        LocalDate period = today.withDayOfMonth(1);
        if (plan != null && plan.from().isAfter(period)) period = plan.from();
        while (doneIn(period)) period = period.plusMonths(1);
        return period;
    }

    public LocalDate dueIn(LocalDate period) {
        return period.withDayOfMonth(Math.min(day, period.lengthOfMonth()));
    }

    public LocalDate nextDue(LocalDate today) {
        return dueIn(nextPeriod(today));
    }

    public long amountIn(LocalDate period) {
        return plan != null && period.equals(plan.once()) ? plan.onceAmount() : amount;
    }
}
