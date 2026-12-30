package vn.botnhacviec.insight.constants;

import java.time.LocalTime;
import java.util.regex.Pattern;

/** Giờ gửi, mức đáng nói và mẫu câu của tổng kết tháng. */
public final class MonthlyReportConstants {

    public static final LocalTime AT = LocalTime.of(8, 0);
    /** Bot ngắt lúc 8 giờ thì vẫn gửi bù trong ngày mùng 1. */
    public static final LocalTime UNTIL = LocalTime.of(21, 0);
    public static final int TOP_COUNT = 3;
    public static final int RISING_COUNT = 2;
    public static final int TABLE_ROWS = 8;
    /** Tăng hoặc giảm ít hơn mức này thì không đáng nói. */
    public static final long MIN_CHANGE = 100_000L;
    public static final int MIN_CHANGE_PERCENT = 120;
    /** Hạn mức gợi ý được làm tròn tới mức này. */
    public static final long ROUND_TO = 100_000L;
    public static final String KEEP_LIMITS = "month-limits";
    public static final String SUGGEST = "month-suggest-";

    public static final Pattern ON = Pattern.compile("^(?:bat|mo|gui) (?:bao cao |tong ket )(?:chi tieu |thu chi |tien )?(?:hang |moi |cuoi )?thang(?: tu dong)?$"
            + "|^(?:bao cao|tong ket) (?:chi tieu |thu chi |tien )?(?:hang |moi )?thang tu dong$"
            + "|^(?:moi|hang|cuoi|dau) thang (?:thi )?(?:tu dong )?(?:gui|tong ket|bao cao)(?: (?:chi tieu|thu chi|tien))?(?: (?:cho|giup) (?:minh|toi))?$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|bo|ngung|dung|thoi) (?:gui )?(?:bao cao |tong ket )(?:chi tieu |thu chi |tien )?(?:hang |moi |cuoi )?thang(?: tu dong)?$");
    public static final Pattern SHOW = Pattern.compile("^(?:cho )?(?:xem )?(?:thu )?tong ket (?:chi tieu |thu chi |tien )?thang (truoc|vua roi|vua qua|\\d{1,2})$"
            + "|^(?:cho )?xem (?:thu )?tong ket (?:chi tieu |thu chi |tien )?thang(?: (nay))?$");

    private MonthlyReportConstants() {
    }
}
