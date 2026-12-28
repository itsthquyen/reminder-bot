package vn.botnhacviec.guard.constants;

/** Giới hạn nhịp nhắn, mã PIN và kết quả xét một tin gửi tới. */
public final class GuardLimits {

    private GuardLimits() {
    }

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
}
