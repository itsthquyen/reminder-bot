package vn.botnhacviec.daily.constants;

/** Giới hạn của thời tiết và tin tức. */
public final class DailyLimits {

    private DailyLimits() {
    }

    public static final int CONNECT_SECONDS = 5;
    public static final int READ_SECONDS = 8;
    public static final int MAX_QUESTION = 90;
    public static final int HEADLINES = 5;
    public static final int MAX_PLACE_ASKED = 40;
    public static final int FORECAST_DAYS_AHEAD = 6;
    public static final int MAX_PLACE_NAME = 60;
    public static final int MAX_CACHED_PLACES = 500;
    /** Từ khả năng mưa này thì nhắc mang áo mưa. */
    public static final int UMBRELLA_PERCENT = 50;
    public static final int MAX_FEED_ITEMS = 10;
    public static final int MAX_HEADLINE = 160;
}
