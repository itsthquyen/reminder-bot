package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;

import java.util.List;

/** Đọc câu trả lời gõ tay thành giá trị mà lệnh /plan hiểu, và gợi ý nút chọn sẵn. */
public interface PlannerAnswerService {

    /** Các nút chọn sẵn cho một câu hỏi. */
    List<PlannerOption> quick(PlannerField field, Turn turn);

    /** Null nếu không đọc được. */
    String read(PlannerAsk ask, String said, Turn turn);
}
