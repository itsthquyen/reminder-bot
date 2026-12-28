package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerOption;

import java.util.List;

/** Các mục có thật của người dùng hoặc nhóm, để chọn bằng tên thay vì nhớ mã số. */
public interface PlannerChoiceService {

    /** @param values các câu trả lời trước đó, vì vài danh sách phụ thuộc vào chúng */
    List<PlannerOption> list(PlannerAsk ask, Turn turn, List<String> values);
}
