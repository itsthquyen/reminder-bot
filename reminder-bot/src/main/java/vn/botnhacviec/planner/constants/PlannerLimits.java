package vn.botnhacviec.planner.constants;

import java.time.LocalTime;

/** Giới hạn và giá trị mặc định của phần kế hoạch. */
public final class PlannerLimits {

    private PlannerLimits() {
    }

    /** Số ký tự tối đa của một lệnh. */
    public static final int MAX_COMMAND = 900;
    /** Câu trả lời dài hơn sẽ không vừa một tin nhắn. */
    public static final int MAX_ANSWER = 3300;
    /** Số ký tự tối đa của một ô. */
    public static final int MAX_FIELD = 350;
    /** Câu nói dài hơn không phải là lệnh. */
    public static final int MAX_SPOKEN = 480;
    public static final int MAX_GROUP_NAME = 100;
    public static final int MAX_NUMBER = 1_000_000;
    public static final long MAX_MONEY = 1_000_000_000_000L;
    public static final int THOUSAND = 1_000;
    public static final int MILLION = 1_000_000;
    /** Theo gam, mililit hoặc cái. */
    public static final long MAX_QUANTITY = 1_000_000_000;
    /** 1 kg = 1.000 g, 1 lít = 1.000 ml. */
    public static final long UNITS_PER_BIG_UNIT = 1_000;
    public static final int MAX_AGENDA_DAYS_AHEAD = 62;
    /** Lịch lặp quá dày thì dừng, khỏi treo bot. */
    public static final int MAX_AGENDA_SLOTS = 20_000;
    public static final int FREE_SLOTS_SHOWN = 3;
    /** Cuộc hẹn dài nhất một ngày. */
    public static final int MAX_DURATION_MINUTES = 1_440;
    public static final int MAX_BUFFER_MINUTES = 720;
    public static final int MAX_CYCLE_DAYS = 60;
    public static final int MAX_MERGED_ENTRIES = 3;
    public static final int MAX_FORECAST_DAYS = 31;
    public static final int LOWEST_PRIORITY = 3;
    /** Việc chưa ước lượng xếp sau mọi mức ưu tiên. */
    public static final int NO_ESTIMATE_RANK = 4;
    public static final int MAX_SESSIONS = 30;
    public static final int MAX_FOCUS_MINUTES = 720;
    /** Điểm cộng cho câu nối tiếp việc vừa làm. */
    public static final int CONTINUATION_BONUS = 50;
    public static final int CODE_LENGTH = 8;
    public static final int QUICK_COUNT = 6;
    public static final int BUTTONS_PER_ROW = 3;
    /** Chi quỹ trên mức này cần hai người duyệt. */
    public static final long DEFAULT_APPROVAL_THRESHOLD = 1_000_000;

    public static final LocalTime WORK_START = LocalTime.of(8, 0);
    public static final LocalTime WORK_END = LocalTime.of(18, 0);
    /** Giờ nhắc khi chờ người khác trả lời. */
    public static final LocalTime FOLLOW_UP_TIME = LocalTime.of(9, 0);
    /** Hạn trong ngày của việc giao sau họp. */
    public static final LocalTime TASK_DEADLINE = LocalTime.of(17, 0);
}
