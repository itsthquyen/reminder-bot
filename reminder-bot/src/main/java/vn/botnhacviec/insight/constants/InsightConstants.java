package vn.botnhacviec.insight.constants;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Mặc định của báo hạn mức, tổng kết tuần và chi bất thường. */
public final class InsightConstants {

    public static final int ALERT_PERCENT = 80;
    public static final DayOfWeek WEEKLY_DAY = DayOfWeek.SUNDAY;
    public static final LocalTime WEEKLY_AT = LocalTime.of(20, 0);
    /** Gửi tổng kết trễ tối đa bao nhiêu phút, quá thì bỏ tuần đó. */
    public static final int WEEKLY_WINDOW_MINUTES = 120;
    /** Chi gấp bao nhiêu phần trăm so với trung bình thì gọi là bất thường. */
    public static final int UNUSUAL_PERCENT = 150;
    public static final long UNUSUAL_MIN_DIFFERENCE = 200_000L;
    /** So với trung bình mấy tháng trước, và cần ít nhất mấy tháng có chi. */
    public static final int HISTORY_MONTHS = 3;
    public static final int MIN_HISTORY_MONTHS = 2;
    public static final int TOP_CATEGORIES = 3;

    public static final int NEAR_PERCENT = 90;
    public static final int FULL_PERCENT = 100;
    public static final int MIN_PERCENT = 10;
    public static final int MAX_HISTORY_MONTHS = 12;
    public static final String LIST_SEPARATOR = ";";
    public static final int MAX_LIST = 10;
    /** Người muốn báo ngay thì cứ bao lâu xem lại sổ một lần. */
    public static final int UNUSUAL_CHECK_MINUTES = 10;

    /** Bước ngữ cảnh: vừa báo một nhóm chi cao, giá trị kèm theo là tên nhóm. */
    public static final String ALERTED_STEP = "ALERTED";

    /** Bước ngữ cảnh: đang nói về một hạn mức, giá trị kèm theo là tên nhóm. */
    public static final String LIMIT_STEP = "LIMIT";
    /** Bước ngữ cảnh: đang nói về tổng kết tuần. */
    public static final String WEEKLY_STEP = "WEEKLY";
    /** Bước ngữ cảnh: vừa gửi tổng kết tháng. */
    public static final String MONTHLY_STEP = "MONTHLY";
    /** Vừa báo hạn mức trong bấy nhiêu giây thì câu sau vẫn nói về nó. */
    public static final long WARNED_SECONDS = 900;
    public static final int MAX_LISTED_ENTRIES = 10;

    /** Trang Thu chi trên web. */
    public static final String FINANCE_PAGE = "/finance";

    private InsightConstants() {
    }
}
