package vn.botnhacviec.reminder.service;

import java.time.Instant;

/** Khi nào thì bỏ một lời nhắc, ví dụ người dùng đang nghỉ phép. Gói kế hoạch cài đặt interface này. */
public interface ReminderPause {

    /** @param foldedContent nội dung lời nhắc đã bỏ dấu, để so với danh sách ngoại lệ */
    boolean skip(long userId, Instant fireAt, String foldedContent);
}
