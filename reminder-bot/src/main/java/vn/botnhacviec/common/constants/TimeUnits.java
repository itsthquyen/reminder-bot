package vn.botnhacviec.common.constants;

/** Đổi đơn vị thời gian. */
public final class TimeUnits {

    private TimeUnits() {
    }

    public static final long SECONDS_PER_MINUTE = 60;
    public static final long SECONDS_PER_HOUR = 60 * SECONDS_PER_MINUTE;
    public static final int MINUTES_PER_HOUR = 60;
    public static final int MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR;
    public static final int MINUTES_PER_WEEK = 7 * MINUTES_PER_DAY;
}
