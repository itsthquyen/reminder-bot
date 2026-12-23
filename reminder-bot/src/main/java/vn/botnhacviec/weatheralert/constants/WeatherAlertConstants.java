package vn.botnhacviec.weatheralert.constants;

import java.time.LocalTime;

public final class WeatherAlertConstants {

    public static final int HEAVY_RAIN_PERCENT = 70;
    /** Mưa từ mức này mỗi giờ (mm) là mưa to. */
    public static final double HEAVY_RAIN_MM = 5;
    public static final int RAIN_PERCENT = 50;
    public static final LocalTime MORNING_CHECK = LocalTime.of(6, 30);
    public static final LocalTime AFTERNOON_CHECK = LocalTime.of(12, 30);
    public static final LocalTime EVENING_CHECK = LocalTime.of(20, 0);
    public static final LocalTime TRIP_CHECK = LocalTime.of(7, 0);
    public static final int DAY_FROM = 6;
    public static final int DAY_TO = 22;
    public static final int AFTERNOON_FROM = 13;
    public static final int EVENING_FROM = 18;
    public static final int MORNING_TO = 12;
    /** Nguồn dự báo lỗi thì thử lại trong bấy nhiêu phút rồi bỏ. */
    public static final int RETRY_MINUTES = 120;
    public static final int MAX_RULES = 20;
    public static final int RAIN_BEFORE_MINUTES = 30;
    public static final int EARLIER_BY_MINUTES = 15;
    /** Xem mưa trong mấy giờ kể từ lúc ra đường. */
    public static final int TRAVEL_HOURS = 2;
    public static final String ALL_DAYS = "1234567";
    public static final String WEEKDAYS = "12345";
    public static final String MORNING = "morning";
    public static final String AFTERNOON = "afternoon";
    public static final String EVENING = "evening";

    // bước ngữ cảnh
    public static final String WARNED_STEP = "WARNED";
    public static final String TRIP_STEP = "TRIP";

    private WeatherAlertConstants() {
    }
}
