package vn.botnhacviec.debt.service;

import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.expense.dto.FinanceContext;

import java.time.LocalDate;
import java.util.List;

/** Câu trả lời và các bước dùng chung của sổ nợ: số dư, xem trước, ghi. */
public interface DebtReplyService {

    /** Số dư của một người, theo đúng chiều nợ. */
    String balance(DebtView d, long amount);

    /** Số tiền trong câu, -1 nếu không đọc được. */
    long amount(String f);

    /** Khoản nợ theo mã, null nếu không còn. */
    DebtView find(long uid, long id);

    /** Xem trước và chờ người dùng xác nhận. */
    String preview(FinanceContext state, DebtView d, String kind, long amount, long now);

    /** Ghi vào sổ rồi báo số dư mới. */
    String apply(long uid, FinanceContext s, DebtView d, String kind, long value, LocalDate today);

    /** Mình còn nợ người này bao nhiêu. */
    String owed(String name, long value);

    /** Danh sách nợ kèm tổng. */
    String report(List<DebtView> rows, boolean receivable);
}
