package vn.botnhacviec.budget.constants;

public final class BudgetConstants {

    /** Tiêu từ mức này trở lên thì cảnh báo sắp hết hạn mức. */
    public static final int WARNING_PERCENT = 80;

    /** Chia nguyên theo phần còn lại, để mốc cảnh báo của hạn mức lẻ không lệch một đồng. */
    public static long warningThreshold(long limit) {
        return limit - limit * (100 - WARNING_PERCENT) / 100;
    }

    private BudgetConstants() {
    }
}
