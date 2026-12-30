package vn.botnhacviec.autopilot.constants;

/** Mã nút và mức đếm của phần tự động. */
public final class AutopilotConstants {

    /** Ngần ấy lần liền gửi mà người dùng không bấm gì thì hỏi một lần có muốn tắt không. */
    public static final int ASK_AFTER = 3;
    public static final int BUTTONS_PER_ROW = 2;
    public static final String TOGGLE = "t-";
    public static final String KEEP = "keep-";
    public static final String STOP = "stop-";
    public static final String BIG_ONLY = "big";
    public static final String ALL = "all";
    public static final String NONE = "none";
    /** Bước ngữ cảnh: vừa mở bảng bật tắt. */
    public static final String PANEL_STEP = "PANEL";

    private AutopilotConstants() {
    }
}
