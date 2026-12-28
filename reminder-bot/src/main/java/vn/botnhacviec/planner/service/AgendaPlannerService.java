package vn.botnhacviec.planner.service;

import vn.botnhacviec.planner.domain.AgendaSlot;
import vn.botnhacviec.planner.domain.Board.Job;
import vn.botnhacviec.planner.domain.Turn;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Lịch hẹn cá nhân: đặt, dời, tìm giờ trống, kỳ nghỉ, việc quá hạn. */
public interface AgendaPlannerService {

    /** Chạy lệnh đã đọc trong {@code turn} và trả câu trả lời. Thay đổi chỉ được ghi khi người dùng bấm Lưu. */
    String handle(Turn turn);

    /** Các khoảng còn trống trong giờ làm việc, từ {@code from} đến hết {@code to}. */
    List<AgendaSlot> gaps(Turn turn, LocalDate from, LocalDate to);

    /** Chuẩn bị tạo một lịch nhắc. {@code waiting} là việc đang chờ phản hồi, null nếu không có. */
    void create(Turn turn, String label, LocalDateTime start, int minutes, int buffer, Job waiting);

    /** Hủy lịch nhắc chờ phản hồi của một việc, nếu còn. */
    void clearWaiting(Turn turn, Job job);
}
