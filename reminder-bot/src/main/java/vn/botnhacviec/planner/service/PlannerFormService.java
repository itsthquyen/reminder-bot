package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.dto.PlannerNext;
import vn.botnhacviec.planner.dto.PlannerOutcome;
import vn.botnhacviec.planner.dto.SpokenSession;

/** Hỏi từng bước của một lệnh /plan cho tới khi đủ thông tin. */
public interface PlannerFormService {

    PlannerOutcome run(SpokenSession place, long scope, String command);

    /** Trả lời câu hỏi đang chờ. */
    PlannerNext answer(SpokenSession place, PlannerForm form, String said);

    /** Hỏi câu kế tiếp, đủ rồi thì ra lệnh hoàn chỉnh. */
    PlannerNext advance(SpokenSession place, PlannerForm original);

    /** Hiện câu hỏi đang chờ. */
    PlannerNext show(SpokenSession place, PlannerForm form);
}
