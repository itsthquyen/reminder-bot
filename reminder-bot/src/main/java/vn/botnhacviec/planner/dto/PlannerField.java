package vn.botnhacviec.planner.dto;

import vn.botnhacviec.planner.constants.PlannerAsk;

import java.util.List;

/** Một câu hỏi trong menu /plan. {@code quick} là các nút chọn sẵn, rỗng thì dùng nút mặc định của loại câu hỏi. */
public record PlannerField(PlannerAsk ask, String question, boolean optional, List<PlannerOption> quick) {
}
