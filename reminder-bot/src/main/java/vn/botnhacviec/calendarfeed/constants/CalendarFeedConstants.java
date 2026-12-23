package vn.botnhacviec.calendarfeed.constants;

import java.time.Duration;

public final class CalendarFeedConstants {

    public static final String PATH = "/lich/";
    public static final String FILE_SUFFIX = ".ics";
    public static final String ONE_PATH = "/lich/le/";
    /** Lấy lịch lặp và lịch âm trong bấy nhiêu ngày tới. */
    public static final int DAYS_AHEAD = 365;
    public static final int DAYS_BEHIND = 30;
    public static final int MAX_EVENTS = 1000;
    /** Một lịch lặp nhiều lần trong ngày chỉ lấy chừng này lần. */
    public static final int MAX_REPEATS = 400;
    public static final int EVENT_MINUTES = 30;
    public static final int WEEK_DAYS = 7;
    public static final Duration ONE_TIME_TTL = Duration.ofHours(24);
    public static final int TOKEN_BYTES = 24;
    public static final String MEDICINE_PREFIX = "uong ";

    private CalendarFeedConstants() {
    }
}
