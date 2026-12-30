package vn.botnhacviec.reminder.service;

/** Nơi nhận thêm một bản của lời nhắc ngoài kênh chat, ví dụ thông báo trên trình duyệt. */
public interface ReminderEcho {

    /** @return true nếu có ít nhất một nơi đã nhận */
    boolean echo(long userId, String text);
}
