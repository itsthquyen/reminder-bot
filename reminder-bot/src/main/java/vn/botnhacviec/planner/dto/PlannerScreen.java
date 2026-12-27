package vn.botnhacviec.planner.dto;

import vn.botnhacviec.channel.OutgoingMessage;

/**
 * Màn hình trả lời một lượt bấm.
 *
 * @param fresh true thì gửi tin mới, giữ nguyên tin có nút vừa bấm (vd bấm Lưu hai lần, tin "Đã lưu" phải còn)
 */
public record PlannerScreen(OutgoingMessage message, boolean fresh) {
}
