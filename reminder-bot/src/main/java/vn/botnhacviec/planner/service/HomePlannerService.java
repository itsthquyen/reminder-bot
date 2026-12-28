package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Turn;

/** Việc nhà: kho đồ, công thức, so giá, công tơ, thùng đồ, hành lý. */
public interface HomePlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);
}
