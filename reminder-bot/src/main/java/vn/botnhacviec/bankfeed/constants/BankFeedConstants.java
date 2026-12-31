package vn.botnhacviec.bankfeed.constants;

import java.time.Duration;

public final class BankFeedConstants {

    public static final String PATH = "/webhook/ngan-hang/{token}";
    /** Nơi điện thoại của người dùng chuyển tin báo của ngân hàng tới. */
    public static final String PHONE_PATH = "/webhook/dien-thoai/{token}";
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
    /** Hai tin cùng tiền cùng chiều gần nhau hơn chừng này mà không ghi giờ hay số dư thì coi là một. */
    public static final long REPEAT_SECONDS = 600;
    /** Tiền ra ở tài khoản này, vào ở tài khoản kia trong khoảng này là chuyển giữa hai tài khoản của mình. */
    public static final long PAIR_SECONDS = 1_800;
    /** Từ mức này mà nội dung không nói gì thì hỏi, vì có thể là chuyển sang tài khoản khác hoặc cho vay. */
    public static final long BIG_UNCLEAR = 5_000_000L;
    /** Đợi một chút trước khi hỏi về tiền vào, vì vế kia của lần chuyển có thể đang tới. */
    public static final long ASK_AFTER_SECONDS = 120;
    /** Một điện thoại gửi nhiều hơn mức này trong một giờ thì chắc là macro bị lặp. */
    public static final int PHONE_PER_HOUR = 120;
    public static final int NIGHT_FROM = 22;
    public static final int NIGHT_UNTIL = 7;
    public static final int LISTED = 8;

    // nút nối ngân hàng
    public static final String ANDROID = "android";
    public static final String IPHONE = "iphone";
    public static final String SEPAY = "sepay";
    public static final String NEW_ADDRESS = "new-address";
    /** Trang web cài từng bước, có dòng báo tin đã tới chưa. */
    public static final String SETUP_PAGE = "/phone";
    public static final String AUTO_ON = "auto-on";
    public static final String AUTO_OFF = "auto-off";
    /** Như bật tự ghi, nhưng trả lời bằng tin mới để hướng dẫn cài và địa chỉ bí mật vẫn còn trên màn hình. */
    public static final String AUTO_KEEP_GUIDE = "auto-keep";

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
