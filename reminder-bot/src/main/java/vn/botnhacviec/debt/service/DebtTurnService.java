package vn.botnhacviec.debt.service;

import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;

import java.time.LocalDate;

/** Hiểu một câu về nợ đã được viết lại theo mẫu chuẩn. */
public interface DebtTurnService {

    /** Null nếu câu không nói về nợ. */
    String handleTurn(long uid, String raw, LocalDate today, FinanceContext state, PendingFinanceAction pending, long now);
}
