package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Việc và dự án: ước lượng, chia buổi, phụ thuộc, mẫu dự án, bấm giờ. */
public interface ProjectPlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);
}
