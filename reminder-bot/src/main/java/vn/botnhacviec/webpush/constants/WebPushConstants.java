package vn.botnhacviec.webpush.constants;

import java.time.Duration;
import java.util.List;

/** Thông số của Web Push (RFC 8291, RFC 8292). */
public final class WebPushConstants {

    /** Chỉ gửi tới dịch vụ đẩy của các trình duyệt, để địa chỉ lạ không khiến máy chủ gọi ra ngoài. */
    public static final List<String> HOSTS = List.of("fcm.googleapis.com", "updates.push.services.mozilla.com", "web.push.apple.com");
    public static final List<String> HOST_SUFFIXES = List.of(".push.apple.com", ".notify.windows.com", ".push.services.mozilla.com");
    public static final int MAX_DEVICES = 10;
    public static final int MAX_BODY = 1000;
    public static final int PUBLIC_KEY_BYTES = 65;
    public static final int AUTH_BYTES = 16;
    public static final int SALT_BYTES = 16;
    public static final int TAG_BITS = 128;
    public static final int RECORD_SIZE = 4096;
    public static final Duration TOKEN_LIFE = Duration.ofHours(12);
    /** Máy tắt quá lâu thì bỏ, lời nhắc cũ không còn ích. */
    public static final int TTL_SECONDS = 4 * 60 * 60;
    public static final Duration TIMEOUT = Duration.ofSeconds(10);
    public static final int GONE = 410;

    private WebPushConstants() {
    }
}
