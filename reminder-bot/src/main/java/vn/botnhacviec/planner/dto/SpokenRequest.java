package vn.botnhacviec.planner.dto;

import java.util.Map;

/** Yêu cầu đã ghép với lệnh trước. {@code namedGroup} là tên nhóm được gọi trong câu, null nếu không có. */
public record SpokenRequest(PlannerAction action, Map<Integer, String> fields, long scope, String namedGroup) {
}
