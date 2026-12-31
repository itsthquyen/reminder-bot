package vn.botnhacviec.briefing.constants;

import java.time.LocalTime;

/** Tin buổi sáng trong khoảng này thì mang theo cả bản gom tin nóng; sớm hoặc muộn hơn thì hai tin đi riêng. */
public final class MorningHours {

    public static final LocalTime EARLIEST = LocalTime.of(5, 0);
    public static final LocalTime LATEST = LocalTime.of(8, 30);
    /** Nếu server tắt đúng giờ tóm tắt, vẫn gửi bù trong vòng bấy nhiêu phút. */
    public static final int WINDOW_MINUTES = 30;

    private MorningHours() {
    }

    public static boolean carriesNews(LocalTime at) {
        return at != null && !at.isBefore(EARLIEST) && !at.isAfter(LATEST);
    }
}
