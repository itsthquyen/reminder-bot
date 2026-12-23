package vn.botnhacviec.dashboard.dto;

public record ReminderDto(long id, String content, String at, String when, boolean recurring,
                           String recurrence, String remindBefore, String status) {
}
