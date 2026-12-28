package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Chăm sóc và ca trực trong nhóm: nhận, đổi, xếp hàng chờ ca. */
public interface RosterPlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);
}
