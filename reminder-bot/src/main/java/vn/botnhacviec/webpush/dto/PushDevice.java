package vn.botnhacviec.webpush.dto;

/** Một trình duyệt đã bật thông báo. p256dh và auth là khóa trình duyệt đưa cho, dạng base64url. */
public record PushDevice(String endpoint, String p256dh, String auth) {
}
