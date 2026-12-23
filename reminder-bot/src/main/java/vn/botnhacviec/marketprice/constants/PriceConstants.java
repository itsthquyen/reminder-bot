package vn.botnhacviec.marketprice.constants;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class PriceConstants {

    /** Vietcombank yêu cầu cách nhau ít nhất 5 phút giữa hai lần hỏi. */
    public static final Duration CACHE = Duration.ofMinutes(30);
    /** Nguồn lỗi thì đợi chừng này mới hỏi lại. */
    public static final Duration RETRY = Duration.ofMinutes(6);
    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration READ_TIMEOUT = Duration.ofSeconds(8);
    public static final LocalTime SEND_AT = LocalTime.of(7, 0);
    public static final int SEND_WINDOW_MINUTES = 120;
    public static final int WEEK_DAYS = 7;
    public static final int TAELS_TO_MACE = 10;
    /** Giá nhảy quá chừng này phần trăm so với lần trước thì coi là số liệu lỗi. */
    public static final int SUSPICIOUS_PERCENT = 30;
    /** Chênh từ chừng này phần trăm mới gọi là nhiều. */
    public static final double BIG_CHANGE_PERCENT = 1;
    /** Giá từ mức này trở lên là giá vàng mỗi lượng. */
    public static final long GOLD_FROM = 1_000_000;
    public static final int MAX_WATCHES = 10;

    public static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final long THOUSAND = 1000;
    public static final int BILLION_DIGITS = 9;
    public static final int LONGEST_MARKET_BREAK_DAYS = 14;
    public static final DateTimeFormatter PNJ_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // bước ngữ cảnh
    public static final String PRICE_STEP = "PRICE";
    public static final String CONVERT_STEP = "CONVERT";
    public static final String WATCH_STEP = "WATCH";

    private PriceConstants() {
    }
}
