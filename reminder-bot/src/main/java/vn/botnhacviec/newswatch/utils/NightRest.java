package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalTime;

/** Giờ không gửi tin nóng. */
public final class NightRest {

    private NightRest() {
    }

    /** Chưa đặt giờ yên lặng thì ban đêm vẫn giữ tin lại, kẻo tin lớn lúc 2 giờ sáng đánh thức người đọc. */
    public static boolean resting(AppUser user, LocalTime at) {
        if (user.getQuietFrom() != null && user.getQuietTo() != null) return user.isQuiet(at);
        return !at.isBefore(NewsWatchConstants.NIGHT_FROM) || at.isBefore(NewsWatchConstants.NIGHT_UNTIL);
    }
}
