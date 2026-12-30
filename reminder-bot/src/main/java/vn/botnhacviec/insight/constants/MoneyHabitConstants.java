package vn.botnhacviec.insight.constants;

import java.time.LocalTime;
import java.util.regex.Pattern;

/** Mặc định, mã nút và mẫu câu của việc nhắc ghi thu chi cuối ngày. */
public final class MoneyHabitConstants {

    public static final LocalTime EVENING_AT = LocalTime.of(21, 0);
    /** Nhắc trễ tối đa bao nhiêu phút, quá thì bỏ ngày đó. */
    public static final int WINDOW_MINUTES = 90;
    /** Bấy nhiêu lần nhắc liền nhau mà không ghi gì thì tự dừng. */
    public static final int MAX_IGNORED = 3;
    /** Đã ghi sổ đủ bấy nhiêu ngày mới mời bật. */
    public static final int DAYS_BEFORE_INVITE = 7;
    public static final int INVITE_LOOK_BACK_DAYS = 30;

    // Phần sau f:money-report: của nút
    public static final String BOTH = "habit-both";
    public static final String EVENING = "habit-evening";
    public static final String WEEKLY = "habit-weekly";
    public static final String DECLINE = "habit-no";
    public static final String NOTHING_TODAY = "habit-none";
    public static final String STOP = "habit-stop";
    public static final String COMPARE_MONTH = "month";
    public static final String LARGEST = "largest";

    public static final Pattern ON = Pattern.compile("^(?:bat )?nhac (?:(?:toi|minh|em|tui) )?ghi (?:so )?(?:chi tieu|thu chi|tien|so)\\b"
            + "(?=.*(?:chua ghi|quen|cuoi ngay|moi toi|hang toi|moi ngay)|$).*$|^bat nhac cuoi ngay$");
    public static final Pattern OFF =
            Pattern.compile("^(?:tat|bo|ngung|dung) nhac (?:(?:toi|minh) )?(?:ghi (?:so )?(?:chi tieu|thu chi|tien|so)|cuoi ngay)$");
    public static final Pattern CLOCK = Pattern.compile("\\b(\\d{1,2}) ?(?:h|gio|:) ?(\\d{2})?\\b");
    public static final int NOON = 12;
    public static final int LAST_HOUR = 23;
    public static final int LAST_MINUTE = 59;

    private MoneyHabitConstants() {
    }
}
