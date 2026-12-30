package vn.botnhacviec.reminder.service;

/** Lời nhắc nào phải gửi riêng một tin, không gộp với lời nhắc khác. Gói nhắc dai cài đặt interface này. */
public interface ReminderAlone {

    boolean alone(long userId, long reminderId);
}
