package vn.botnhacviec.reminder.dto;

/** Bot vừa gửi một lời nhắc vào chat này. Dùng để hiểu câu trả lời ngay sau đó như "xong rồi", "15 phút nữa nhắc lại". */
public record ReminderSent(long accountId, long reminderId) {}
