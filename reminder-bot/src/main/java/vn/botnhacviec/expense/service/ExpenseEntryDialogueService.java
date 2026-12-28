package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Hiểu một câu thu chi sau khi đã rõ ví và chủ đề: chuyến đi, báo cáo, ghi khoản mới. */
public interface ExpenseEntryDialogueService {

    /** Câu trả lời, rỗng nếu câu không nói về thu chi. Không trừ tiền khi câu còn mơ hồ mà hỏi lại. */
    Optional<String> respond(AppUser user, Long account, String raw, FinanceContext state);
}
