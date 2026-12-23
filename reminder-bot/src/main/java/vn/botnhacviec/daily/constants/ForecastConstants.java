package vn.botnhacviec.daily.constants;

import java.time.Duration;

public final class ForecastConstants {

    public static final double HANOI_LATITUDE = 21.0285;
    public static final double HANOI_LONGITUDE = 105.8542;
    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration READ_TIMEOUT = Duration.ofSeconds(8);
    public static final Duration CACHE = Duration.ofMinutes(20);
    public static final int MAX_CACHED = 500;

    private ForecastConstants() {
    }
}
