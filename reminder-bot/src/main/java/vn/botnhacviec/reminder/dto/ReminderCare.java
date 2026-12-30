package vn.botnhacviec.reminder.dto;

import java.time.Period;
import java.util.List;

/**
 * Phần thêm của một lời nhắc.
 *
 * @param afterDone khoảng cách tới lần sau tính từ lúc bấm Xong, null nếu không dùng
 * @param turns     tên những người luân phiên, rỗng nếu không dùng
 * @param ignored   số lần liền nhau không ai bấm gì; âm là đã bảo đừng hỏi
 */
public record ReminderCare(long reminderId, long userId, Period afterDone, List<String> turns, int turnIndex, int ignored) {

    public static ReminderCare empty(long reminderId, long userId) {
        return new ReminderCare(reminderId, userId, null, List.of(), 0, 0);
    }

    /** Người tới lượt, null nếu không luân phiên. */
    public String current() {
        return turns.isEmpty() ? null : turns.get(Math.floorMod(turnIndex, turns.size()));
    }

    public ReminderCare withIgnored(int count) {
        return new ReminderCare(reminderId, userId, afterDone, turns, turnIndex, count);
    }

    public ReminderCare nextTurn() {
        return new ReminderCare(reminderId, userId, afterDone, turns, turns.isEmpty() ? 0 : (turnIndex + 1) % turns.size(), 0);
    }
}
