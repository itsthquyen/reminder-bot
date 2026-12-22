package vn.botnhacviec.reminder.service;

/**
 * Gửi MỘT nhắc đã được scheduler "nhận việc" (status = SENDING).
 * Gọi API nền tảng nằm NGOÀI transaction để không giữ khóa DB lâu.
 */
public interface ReminderDeliveryService {

    void deliver(long reminderId);
}
