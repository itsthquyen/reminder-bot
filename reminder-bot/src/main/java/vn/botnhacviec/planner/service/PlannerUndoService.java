package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Turn;

/** Nhớ và trả lại lần lưu gần nhất. */
public interface PlannerUndoService {

    /**
     * Gọi sau khi các thay đổi đã chạy.
     *
     * @return mã hoàn tác, null nếu lần lưu này không đảo lại được
     */
    String remember(Turn turn, String chat, Board before, long revision, String label);

    /** Trả lại trạng thái trước lần lưu có mã {@code code}. */
    String apply(Turn turn, String chat, String code, long revision);
}
