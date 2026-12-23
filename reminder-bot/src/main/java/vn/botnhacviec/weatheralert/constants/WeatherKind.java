package vn.botnhacviec.weatheralert.constants;

/** Trời thế nào thì nhắc. */
public enum WeatherKind {
    RAIN("rain", 50),
    DRY("dry", 40),
    HEAT("heat", 35),
    COLD("cold", 15),
    WIND("wind", 40);

    private final String code;
    private final int threshold;

    WeatherKind(String code, int threshold) {
        this.code = code;
        this.threshold = threshold;
    }

    public String code() {
        return code;
    }

    /** Mức mặc định: % mưa, độ C hoặc km/h. */
    public int threshold() {
        return threshold;
    }
}
