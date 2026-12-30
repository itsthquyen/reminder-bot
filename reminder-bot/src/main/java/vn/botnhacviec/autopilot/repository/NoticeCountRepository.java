package vn.botnhacviec.autopilot.repository;

import vn.botnhacviec.feature.constants.NoticeTopic;

import java.time.LocalDate;

/** Bảng auto_notice: mấy lần liền gửi mà người dùng không bấm gì. */
public interface NoticeCountRepository {

    /** Đếm thêm một lần, mỗi ngày chỉ một lần. Trả về số lần liền, tính cả lần này. */
    int count(long userId, NoticeTopic topic, LocalDate day);

    void reset(long userId, NoticeTopic topic);

    /** Giành quyền hỏi. False nếu đã hỏi từ trước. */
    boolean claimAsk(long userId, NoticeTopic topic);
}
