package vn.botnhacviec.planner.repository;

import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.Draft;
import vn.botnhacviec.planner.domain.PlannerSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Bảng kế hoạch, bản nháp và dữ liệu trò chuyện tạm. Nội dung được mã hóa. */
public interface PlannerBoardRepository {

    /** Khóa không gian rồi đọc bảng kế hoạch, bảng trống nếu chưa có. */
    PlannerSnapshot lock(long workspace);

    /** Các không gian có lời mời nhận ca đã hết hạn. Dọn luôn bản nháp quá hạn. */
    List<Long> due(Instant now);

    /** Ghi bảng và tăng số phiên bản. */
    void save(long workspace, PlannerSnapshot data);

    /** Bỏ bản nháp đang chờ lưu. */
    void clear(long account, long ws);

    void draft(long account, long ws, Instant expires, Draft draft);

    Optional<Draft> draft(long account, long ws, Instant now);

    /** Bản sao độc lập, giữ trạng thái trước khi một lệnh sửa bảng. */
    Board copy(Board board);

    /** Quên dữ liệu trò chuyện tạm theo loại. */
    void forget(long account, long ws, String kind);

    /** Giữ dữ liệu trò chuyện tạm đến {@code expires}. */
    void keep(long account, long ws, String kind, Instant expires, Object data);

    /** Dữ liệu trò chuyện tạm còn hạn. */
    <T> Optional<T> kept(long account, long ws, String kind, Instant now, Class<T> type);

    /** Vai trò trong nhóm đang hoạt động, chuỗi rỗng nếu không thuộc nhóm. */
    String role(long ws, long uid);

    /** Lưu mã liên kết lịch của một thiết bị, {@code token} null để ngắt. */
    void device(long uid, String name, String token);

    /** Chủ của liên kết lịch theo mã băm. */
    Optional<Long> owner(String hash);

    /** Ngắt mọi thiết bị của một người. */
    void revokeAll(long uid);

    /** Đặt kỳ nghỉ, {@code end} null để hủy. */
    void holiday(long uid, Instant start, Instant end, String except);

    /** Lượt nhắc này có rơi vào kỳ nghỉ và không thuộc ngoại lệ không. */
    boolean skip(long uid, Instant now, String title);
}
