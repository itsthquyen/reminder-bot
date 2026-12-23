package vn.botnhacviec.budget.repository;

/** Bảng budget_excluded_entry: khoản chi không tính vào hạn mức. */
public interface BudgetExclusionRepository {

    void insert(long userId, long entryId);

    int delete(long userId, long entryId);
}
