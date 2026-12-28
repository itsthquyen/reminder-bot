package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Việc chung của nhóm: chốt bình chọn, giao việc, chi quỹ, chia sẻ, tiến độ. */
public interface TeamPlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);
}
