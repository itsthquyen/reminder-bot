package vn.botnhacviec.budget.constants;

public final class BudgetConstants {

    /** Tiêu từ mức này trở lên thì cảnh báo sắp hết hạn mức. */
    public static final int WARNING_PERCENT = 80;

    /** Chia nguyên theo phần còn lại, để mốc cảnh báo của hạn mức lẻ không lệch một đồng. */
    public static long threshold(long limit, int percent) {
        return limit - limit * (100 - percent) / 100;
    }

    /** Tên nhóm dài hơn thì nhiều khả năng là câu khác. */
    public static final int MAX_NAME_WORDS = 4;

    private BudgetConstants() {
    }
}
