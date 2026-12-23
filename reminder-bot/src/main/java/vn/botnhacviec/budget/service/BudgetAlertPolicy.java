package vn.botnhacviec.budget.service;

import java.time.LocalDate;

/** Khi nào thì báo một hạn mức. Người dùng tự chỉnh mức, tắt, hoặc xin chỉ báo một lần. */
public interface BudgetAlertPolicy {

    /** Tiêu từ số tiền này trở lên thì coi là sắp hết. */
    long threshold(long userId, long limit);

    /** Có báo kèm khoản vừa ghi không. Trả true là coi như đã báo. */
    boolean shouldWarn(long userId, LocalDate date, String category, long limit, long spent);
}
