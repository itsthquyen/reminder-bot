package vn.botnhacviec.newswatch.constants;

import java.time.Duration;

/** Chủ đề theo dõi. Mỗi người bật, tắt và chỉnh riêng từng chủ đề. Tên nằm trong dữ liệu đã lưu nên không được đổi. */
public enum NewsTopic {
    POLITICS("chính trị", "🌏", Duration.ofHours(24), Duration.ofHours(6), Duration.ofHours(6), 2),
    AI("AI", "🤖", Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(12), 3);

    private final String shown;
    private final String icon;
    private final Duration story;
    private final Duration event;
    private final Duration spread;
    private final int samePlaceLines;

    NewsTopic(String shown, String icon, Duration story, Duration event, Duration spread, int samePlaceLines) {
        this.shown = shown;
        this.icon = icon;
        this.story = story;
        this.event = event;
        this.spread = spread;
        this.samePlaceLines = samePlaceLines;
    }

    public String shown() { return shown; }

    public String icon() { return icon; }

    /** Quá lâu so với bài đầu thì bài mới là diễn biến khác, không gộp vào chuyện cũ nữa. */
    public Duration story() { return story; }

    /** Lúc mới xảy ra, mỗi báo gọi một kiểu; trong khoảng này chung sự việc và chung nước, chung hãng là đủ để gộp. */
    public Duration event() { return event; }

    /** Các báo đưa trong khoảng này thì tính là cùng đưa. Tin AI thường ra ban đêm giờ Việt Nam, báo Việt viết lại vào sáng và trưa hôm sau. */
    public Duration spread() { return spread; }

    /** Một điểm nóng hoặc một hãng chiếm nhiều nhất bấy nhiêu dòng trong bản gom. */
    public int samePlaceLines() { return samePlaceLines; }
}
