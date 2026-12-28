package vn.botnhacviec.expense.service;

import static vn.botnhacviec.language.utils.SpendingText.*;

/** Việc thu chi đang nói dở trong một chat. */
public interface ExpenseSessionService {

    /** Bỏ bản nháp và câu đang chờ xác nhận. */
    void clear(Long account);

    /** Đang chờ đồng ý xóa một khoản. */
    boolean deletePending(long account);
}
