package vn.botnhacviec.bankfeed.dto;

/**
 * Phần chữ trong gói tin điện thoại gửi tới.
 *
 * @param text     nguyên văn thông báo hoặc SMS
 * @param amount   số tiền khi iPhone báo một lần chạm thẻ, null nếu là thông báo thường
 * @param merchant nơi nhận tiền của lần chạm thẻ đó
 */
public record PhoneNotice(String text, String amount, String merchant) {
}
