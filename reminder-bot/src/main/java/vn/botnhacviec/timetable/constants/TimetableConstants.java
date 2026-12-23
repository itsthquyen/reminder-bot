package vn.botnhacviec.timetable.constants;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class TimetableConstants {

    public static final int BEFORE_MINUTES = 15;
    public static final int MAX_BEFORE_MINUTES = 24 * 60 - 1;
    public static final int MAX_SLOTS = 100;
    public static final int DAYS_IN_WEEK = 7;
    /** Tìm buổi gần nhất trong bấy nhiêu ngày tới. */
    public static final int LOOK_AHEAD_DAYS = 60;
    public static final List<String> DAY_CODES = List.of("MO", "TU", "WE", "TH", "FR", "SA", "SU");
    /** Giờ bắt đầu thường gặp của các ca, khi người dùng không nói giờ. */
    public static final Map<String, LocalTime> SHIFT_TIMES = Map.of("ca sang", LocalTime.of(6, 0), "ca chieu", LocalTime.of(14, 0), "ca dem", LocalTime.of(22, 0),
            "ca toi", LocalTime.of(18, 0), "ca gay", LocalTime.of(10, 0), "ca hanh chinh", LocalTime.of(8, 0));
    public static final LocalTime DEFAULT_SHIFT_TIME = LocalTime.of(8, 0);
    /** Thời khóa biểu không có giờ tan nên coi mỗi buổi dài chừng này. */
    public static final int CLASS_HOURS = 2;
    public static final LocalTime DAY_STARTS = LocalTime.of(7, 0);
    public static final LocalTime DAY_ENDS = LocalTime.of(22, 0);

    // bước ngữ cảnh, giá trị kèm theo là tên môn hoặc ca
    public static final String CLEAR_STEP = "CLEAR";
    public static final String SKIPPED_STEP = "SKIPPED";
    public static final String ASKED_STEP = "ASKED";
    public static final String SHIFT_STEP = "SHIFT";

    private TimetableConstants() {
    }
}
