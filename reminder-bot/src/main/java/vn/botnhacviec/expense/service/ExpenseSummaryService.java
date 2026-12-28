package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.ledger.constants.ReportScope;
import vn.botnhacviec.ledger.dto.FinanceContext;
import java.time.LocalDate;

/** Báo cáo thu chi theo kỳ, danh mục, nguồn thu. */
public interface ExpenseSummaryService {

    /** Null nếu đó là hóa đơn đã lưu, để bộ khác trả lời. */
    String summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope,FinanceContext state);
}
