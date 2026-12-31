package vn.botnhacviec.feedback.constants;

/** Giữ và hiện thống kê các lần bot chưa hiểu trong bao nhiêu ngày. */
public final class FeedbackLimits {

    public static final int KEPT_DAYS = 27;
    public static final int SHOWN_DAYS = 6;

    // Góp ý gửi tới chủ bot
    public static final int NOTES_PER_DAY = 5;
    public static final int MIN_NOTE = 4;
    public static final int MAX_NOTE = 800;
    public static final int NOTES_SHOWN = 10;
    public static final long KEEP_NOTE_SECONDS = 180L * 86_400;
    /** Bước ngữ cảnh: đã hỏi muốn góp ý gì, giá trị là loại góp ý. */
    public static final String WAITING = "WAITING";

    private FeedbackLimits() {
    }
}
