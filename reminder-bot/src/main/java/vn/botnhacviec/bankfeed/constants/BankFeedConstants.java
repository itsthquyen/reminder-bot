package vn.botnhacviec.bankfeed.constants;

import java.time.Duration;

public final class BankFeedConstants {

    public static final String PATH = "/webhook/ngan-hang/{token}";
    public static final String SIGNATURE_HEADER = "X-SePay-Signature";
    public static final String TIMESTAMP_HEADER = "X-SePay-Timestamp";
    public static final String SIGNATURE_PREFIX = "sha256=";
    public static final String HMAC = "HmacSHA256";
    public static final String IN = "in";
    /** Tin quá cũ có thể là tin bị phát lại. */
    public static final Duration MAX_AGE = Duration.ofMinutes(5);
    public static final int MAX_BODY = 20_000;
    public static final int MAX_CONTENT = 500;
    public static final long MAX_AMOUNT = 100_000_000_000L;
    public static final int NIGHT_FROM = 22;
    public static final int NIGHT_UNTIL = 7;
    public static final int LISTED = 8;

    // bước ngữ cảnh; EVENT giữ mã giao dịch đang hỏi
    public static final String EVENT_STEP = "EVENT";
    public static final String CONNECT_STEP = "CONNECT";
    public static final String DISCONNECT_STEP = "DISCONNECT";
    /** Vừa ghi xong một giao dịch. */
    public static final String WROTE_STEP = "WROTE";
    /** Vừa đọc một tin báo người dùng dán vào, chờ đồng ý. */
    public static final String ALERT_STEP = "ALERT";
    public static final String ALERT_YES = "alert-yes";
    public static final String ALERT_NO = "alert-no";

    private BankFeedConstants() {
    }
}
