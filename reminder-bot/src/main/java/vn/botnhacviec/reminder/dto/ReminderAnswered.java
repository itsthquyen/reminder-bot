package vn.botnhacviec.reminder.dto;

/** Người dùng đã xử lý một lời nhắc. done là bấm xong; hoãn hoặc hủy thì là false. */
public record ReminderAnswered(long userId, long reminderId, boolean done) {
}
