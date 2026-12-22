package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.DebtBalance;

import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface FinanceFocusService {

    /** Bot đang hỏi thêm điều gì về tiền: UNIT, DIRECTION…, null nếu không hỏi gì. */
    String pendingAction(long uid,long account);

    String pendingText(long uid,long account);

    List<DebtBalance> balances(long uid);

    /** Khoản nợ đang nói tới trong chat này. */
    Optional<DebtBalance> lastBalance(long uid,long account);

    /** Đang chờ người dùng đồng ý, hủy hoặc bổ sung cho một thao tác tiền. */
    boolean awaiting(long uid,long account);

    /** Khoản đang nói tới ngay trước tin này, 0 nếu đã đổi chủ đề. */
    long entryFocus(long uid,long account);

    /** Việc vừa làm với khoản nợ đang nói tới là một lần trả. */
    boolean lastDebtWasPayment(long uid,long account);

    String budgetFocus(long uid,long account);

    Optional<Long> debtForReminder(long uid,long account,String text);
}
