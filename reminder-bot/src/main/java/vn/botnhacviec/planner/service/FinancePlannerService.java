package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Tiền: cọc, ứng, hoàn đơn, tách hóa đơn, kiểm ví, dòng tiền, khóa sổ. */
public interface FinancePlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);
}
