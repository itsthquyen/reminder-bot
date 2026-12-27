package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;

public interface PlannerService {

    /** Chạy một câu /plan. Null nếu câu không thuộc kế hoạch. */
    PlannerOutcome run(UserContext user, Workspace group, String chat, String input);

    /** Như {@link #run} nhưng trả chữ thuần, dùng khi gõ lệnh. */
    String answer(UserContext user, Workspace group, String chat, String input);

    /** Trả lại trạng thái trước lần lưu có mã {@code code}. */
    PlannerOutcome undo(UserContext user, Workspace group, String chat, long scope, String code);
}
