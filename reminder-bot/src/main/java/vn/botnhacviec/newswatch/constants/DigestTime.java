package vn.botnhacviec.newswatch.constants;

/** Ba bản gom trong ngày, theo giờ của người nhận. */
public enum DigestTime {
    MORNING(7, "☀️ Tin nóng sáng %s"),
    NOON(12, "📰 Tin nóng trưa %s"),
    EVENING(20, "🌙 Tin nóng tối %s");

    private final int hour;
    private final String title;

    DigestTime(int hour, String title) {
        this.hour = hour;
        this.title = title;
    }

    public int hour() { return hour; }

    /** Tiêu đề bản gom, %s là ngày. */
    public String title() { return title; }
}
