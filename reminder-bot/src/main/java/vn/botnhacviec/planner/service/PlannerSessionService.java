package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.SpokenSession;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

import java.util.List;
import java.util.Optional;

/** Người đang nói ở đâu, có quyền gì, và biểu mẫu đang hỏi dở. */
public interface PlannerSessionService {

    /** Bỏ biểu mẫu đang hỏi dở. */
    void leave(UserContext user, Workspace group);

    /** Các nhóm đang hoạt động mà người dùng tham gia, mới trước cũ sau. */
    List<PlannerOption> groups(SpokenSession place);

    /** Biểu mẫu đang hỏi dở của chính người này trong đoạn chat này. */
    Optional<PlannerForm> form(SpokenSession place);

    /** Mở một lượt đọc trong giao dịch hiện tại. Từ chối nếu người dùng không thuộc nhóm. */
    Turn turn(SpokenSession place, long scope);
}
