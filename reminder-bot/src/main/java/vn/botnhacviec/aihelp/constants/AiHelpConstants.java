package vn.botnhacviec.aihelp.constants;

public final class AiHelpConstants {

    public static final int DAILY_LIMIT = 10;
    public static final int MAX_DAILY_LIMIT = 50;
    /** Trần mặc định cho cả bot mỗi tháng, đổi bằng AI_MONTHLY_LIMIT. */
    public static final int MONTHLY_LIMIT = 1000;
    public static final int MAX_TEXT = 300;
    public static final int MAX_COMMAND = 200;
    public static final int HISTORY_SHOWN = 10;

    /** Đợi người dùng đồng ý; giá trị là câu lệnh sẽ chạy. */
    public static final String CONFIRM_STEP = "CONFIRM";
    public static final String TALK_STEP = "TALK";
    public static final String CLEAR_STEP = "CLEAR";

    private AiHelpConstants() {
    }
}
