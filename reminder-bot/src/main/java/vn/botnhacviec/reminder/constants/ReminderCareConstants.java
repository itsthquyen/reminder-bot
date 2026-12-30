package vn.botnhacviec.reminder.constants;

import java.time.LocalTime;
import java.util.List;

/** Giới hạn và giờ của việc hoãn, gộp tin, hỏi lại khi bị bỏ qua. */
public final class ReminderCareConstants {

    public static final LocalTime TONIGHT = LocalTime.of(20, 0);
    public static final LocalTime MORNING = LocalTime.of(8, 0);
    /** Sát giờ tối quá thì không mời hoãn tới tối. */
    public static final int TONIGHT_MARGIN_MINUTES = 90;
    /** Bị bỏ qua đúng bấy nhiêu lần liền nhau thì hỏi. */
    public static final List<Integer> ASK_AFTER = List.of(5, 20);
    public static final int NEVER_ASK = -1;
    /** Gộp tối đa mấy lời nhắc vào một tin; mã của chúng phải vừa 64 byte dữ liệu nút. */
    public static final int MAX_MERGED = 5;
    public static final String MERGED = "m:";
    public static final int BUTTONS_PER_ROW = 2;

    private ReminderCareConstants() {
    }
}
