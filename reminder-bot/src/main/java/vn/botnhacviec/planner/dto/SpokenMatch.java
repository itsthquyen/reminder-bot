package vn.botnhacviec.planner.dto;

import java.util.Map;

/**
 * Lệnh đoán được từ một câu nói.
 *
 * @param values       các ô đã nói, theo số thứ tự ô
 * @param continuation câu này sửa lệnh trước, không phải lệnh mới
 */
public record SpokenMatch(PlannerAction action, Map<Integer, String> values, boolean continuation) {
}
