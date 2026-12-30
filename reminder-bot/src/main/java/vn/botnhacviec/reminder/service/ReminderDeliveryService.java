package vn.botnhacviec.reminder.service;

import java.util.List;

/**
 * Gửi MỘT nhắc đã được scheduler "nhận việc" (status = SENDING).
 * Gọi API nền tảng nằm NGOÀI transaction để không giữ khóa DB lâu.
 */
public interface ReminderDeliveryService {

    void deliver(long reminderId);

    /** Gửi cả lượt vừa nhận. Việc của cùng một người thì gộp vào một tin, trừ nhắc dai, việc nhóm và khoản nợ. */
    void deliverAll(List<Long> reminderIds);
}
