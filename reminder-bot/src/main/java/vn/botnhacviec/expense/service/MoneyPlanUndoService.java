package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;
import java.time.LocalDate;
import static vn.botnhacviec.language.utils.SpendingText.*;

/** Hoàn tác một lần chuyển ví hoặc ứng hộ. */
public interface MoneyPlanUndoService {

    /** Xem trước sẽ hoàn tác gì. */
    MoneyPlanDecision reversal(long uid,String ref,LocalDate day);

    /** Hoàn tác thật. */
    String reverse(long uid,MoneyPlan plan);
}
