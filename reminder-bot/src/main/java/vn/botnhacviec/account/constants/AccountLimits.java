package vn.botnhacviec.account.constants;

/** Giới hạn đăng nhập, mã PIN và trang quản trị. */
public final class AccountLimits {

    private AccountLimits() {
    }

    public static final int SESSION_REVOKES_PER_MINUTE = 3;
    public static final int MAX_PAGE = 1_000_000;
    public static final int MAX_SEARCH = 100;
    /** Chat có tin trong 7 ngày thì tính là đang hoạt động. */
    public static final long ACTIVE_WINDOW_SECONDS = 7 * 24 * 60 * 60;
    public static final int PAGE_SIZE = 20;
    public static final int PHRASES_SHOWN = 200;
    /** Số người được đếm nhịp cùng lúc. */
    public static final int MAX_RATE_BUCKETS = 50_000;
    public static final long RATE_WINDOW_SECONDS = 60;
    public static final int PIN_ROUNDS = 600_000;
    public static final int HASH_BITS = 256;
    public static final int MAX_PIN_FAILURES = 5;
    public static final int SALT_BYTES = 16;
    /** Nhắn quá nhanh, đã báo một lần nên im lặng. */
    public static final int GATE_TOO_FAST = 2;
    /** Tài khoản đang bị khóa. */
    public static final int GATE_BLOCKED = 3;
    /** Chat đã khóa bằng mã PIN. */
    public static final int GATE_CHAT_LOCKED = 4;
    public static final int MAX_PASSWORD = 256;
    public static final int MIN_PASSWORD = 12;
    public static final int REGISTRATIONS_PER_MINUTE = 5;
    public static final int LOGINS_PER_IP = 40;
    public static final int LOGINS_PER_ACCOUNT = 8;
    /** Ghi lần dùng gần nhất thưa ra, khỏi cập nhật ở mọi yêu cầu. */
    public static final int SESSION_TOUCH_MINUTES = 5;
    public static final int TOKEN_BYTES = 32;
}
