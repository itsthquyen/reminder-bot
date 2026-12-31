package vn.botnhacviec.newswatch.constants;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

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

    /** Bản gom đang tới lượt vào lúc này. Rỗng khi chưa tới giờ hoặc đã trễ quá. */
    public static Optional<DigestTime> due(LocalDateTime local) {
        return Arrays.stream(values()).filter(d -> {
            LocalDateTime at = local.toLocalDate().atTime(d.hour, 0);
            return !local.isBefore(at) && !local.isAfter(at.plusMinutes(NewsWatchConstants.DIGEST_WINDOW_MINUTES));
        }).findFirst();
    }

    public int hour() { return hour; }

    /** Tiêu đề bản gom, %s là ngày. */
    public String title() { return title; }
}
