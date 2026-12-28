package vn.botnhacviec.personalitem.constants;

import java.time.LocalTime;

/** Giới hạn của dự án, thói quen, hóa đơn, mục tiêu. */
public final class PersonalItemLimits {

    private PersonalItemLimits() {
    }

    public static final int MAX_REPLY = 3700;
    public static final int CUT_REPLY = 3650;
    public static final int DOCUMENT_PREVIEW = 400;
    public static final int ITEMS_SHOWN = 40;
    public static final int MAX_NEW_TASKS = 20;
    /** Ngày sinh không có năm được lưu bằng năm này. Đây là năm nhuận nên giữ được 29/2. */
    public static final int ANY_YEAR = 2_000;
    public static final int LIST_PREVIEW = 300;
    public static final LocalTime MORNING = LocalTime.of(8, 0);
    public static final LocalTime TASK_TIME = LocalTime.of(9, 0);
    public static final int MAX_TITLE = 160;
    public static final int MAX_DOCUMENT = 30_000;
    public static final int MAX_DETAIL = 3_000;
    public static final int LOWEST_PRIORITY = 3;
    public static final int MAX_CHECKLIST_LINE = 3_000;
}
