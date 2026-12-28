package vn.botnhacviec.expense.service;

import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import java.time.LocalDate;

/** Hóa đơn nhiều phần: ghi cả hóa đơn một lần, hoặc sửa tiền của một phần. */
public interface BillPartService {

    /** Null nếu câu không phải hóa đơn nhiều phần. */
    String combined(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction pending,long now);

    /** Null nếu câu không sửa phần nào. */
    String changePart(long uid,String text,FinanceContext s,PendingFinanceAction p,long now);
}
