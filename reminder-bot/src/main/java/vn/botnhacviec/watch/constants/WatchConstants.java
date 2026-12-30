package vn.botnhacviec.watch.constants;

import java.time.Duration;

/** Báo nhịp tim cho dịch vụ giám sát bên ngoài. */
public final class WatchConstants {

    public static final Duration TIMEOUT = Duration.ofSeconds(10);
    /** Sao lưu chạy mỗi ngày; quá mức này mà chưa có bản mới thì báo hỏng. */
    public static final Duration MAX_BACKUP_AGE = Duration.ofHours(26);
    /** Việc theo giờ chạy nửa phút một lần; im lâu hơn mức này là luồng đã kẹt. */
    public static final Duration MAX_SILENCE = Duration.ofMinutes(10);
    /** Thêm vào cuối đường dẫn để báo hỏng, theo quy ước của Healthchecks.io. */
    public static final String FAIL_SUFFIX = "/fail";

    private WatchConstants() {
    }
}
