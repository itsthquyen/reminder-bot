package vn.botnhacviec.aihelp.constants;

import java.time.Duration;

public final class AiHelpConstants {

    public static final int DAILY_LIMIT = 10;
    public static final int MAX_DAILY_LIMIT = 50;
    /** Trần mặc định cho cả bot mỗi tháng, đổi bằng AI_MONTHLY_LIMIT. */
    public static final int MONTHLY_LIMIT = 200;
    public static final int MAX_TEXT = 300;
    public static final int MAX_COMMAND = 200;
    /** Đọc ra từ mức này thì chắc là đã hiểu đơn vị; nhỏ hơn thì chỉ mới thấy con số trần. */
    public static final long CLEAR_AMOUNT = 1_000;
    public static final int HISTORY_SHOWN = 10;

    /** Nút nhờ AI đoán còn dùng được trong bấy lâu. */
    public static final Duration OFFER_FOR = Duration.ofMinutes(15);
    /** Ngăn câu lệnh, mẫu câu và mẫu lệnh khi cất chung trong ngữ cảnh. */
    public static final String PARTS = "\n";

    /** Đợi người dùng đồng ý; giá trị là câu lệnh sẽ chạy, kèm mẫu câu để nhớ nếu có. */
    public static final String CONFIRM_STEP = "CONFIRM";
    public static final String TALK_STEP = "TALK";
    public static final String CLEAR_STEP = "CLEAR";

    private AiHelpConstants() {
    }
}
