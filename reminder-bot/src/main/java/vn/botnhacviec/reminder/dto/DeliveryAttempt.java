package vn.botnhacviec.reminder.dto;

/** Một lần thử gửi. accountId null khi gửi trong nhóm hoặc không có kênh nào. */
public record DeliveryAttempt(Long accountId, boolean success, String error) {
}
