package vn.botnhacviec.channel.constants;

/** Giới hạn của Telegram và Zalo. */
public final class ChannelLimits {

    private ChannelLimits() {
    }

    public static final int CONNECT_SECONDS = 10;
    /** Chờ thêm sau thời gian Telegram giữ kết nối. */
    public static final long POLL_MARGIN_SECONDS = 20;
    public static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;
    public static final int MAX_CAPTION = 1_000;
    /** Chờ trước khi thử lại, mỗi lần lỗi tăng gấp đôi. */
    public static final long FIRST_BACKOFF_MS = 1_000;
    public static final long MAX_BACKOFF_MS = 60_000;
    public static final int MIN_ADMIN_KEY = 16;
    public static final int VERIFIER_BYTES = 32;
    public static final int STATE_BYTES = 16;
    /** Đổi token sớm trước khi hết hạn. */
    public static final int TOKEN_MARGIN_MINUTES = 5;
    public static final int ZALO_READ_SECONDS = 20;
}
