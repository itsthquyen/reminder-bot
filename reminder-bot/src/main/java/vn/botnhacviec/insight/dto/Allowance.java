package vn.botnhacviec.insight.dto;

/** Còn tiêu được bao nhiêu. left âm là đã vượt hạn mức. */
public record Allowance(String category, long limit, long spent, long unpaidBills, int daysLeft) {

    public long left() {
        return limit - spent - unpaidBills;
    }

    public long perDay() {
        return Math.max(0, left()) / Math.max(1, daysLeft);
    }
}
