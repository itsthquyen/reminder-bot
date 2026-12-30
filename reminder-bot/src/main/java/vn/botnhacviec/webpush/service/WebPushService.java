package vn.botnhacviec.webpush.service;

import vn.botnhacviec.webpush.dto.PushDevice;

/** Thông báo đẩy trên các trình duyệt người dùng đã bật. */
public interface WebPushService {

    /** Khóa công khai để trình duyệt đăng ký, tạo ở lần gọi đầu tiên. */
    String publicKey();

    /** Nhớ máy này và gửi thử một thông báo. */
    void subscribe(long userId, PushDevice device);

    void unsubscribe(long userId, String endpoint);

    /** Trả về số máy đã nhận. Lỗi ở một máy không ảnh hưởng máy khác. */
    int send(long userId, String body);
}
