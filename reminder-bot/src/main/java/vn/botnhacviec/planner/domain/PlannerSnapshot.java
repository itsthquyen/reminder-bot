package vn.botnhacviec.planner.domain;

/** Bảng kế hoạch kèm số phiên bản, để biết dữ liệu có đổi giữa lúc xem trước và lúc lưu không. */
public record PlannerSnapshot(long revision, Board board) {
}
