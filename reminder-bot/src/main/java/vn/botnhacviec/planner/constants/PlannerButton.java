package vn.botnhacviec.planner.constants;

/** Mã một chữ trong dữ liệu nút bấm. Nút trong tin nhắn cũ vẫn mang mã này nên không được đổi. */
public final class PlannerButton {

    private PlannerButton() {
    }

    /** Về menu. */
    public static final String MENU = "m";
    /** Xem danh sách lệnh gõ tay. */
    public static final String HELP = "h";
    /** Chọn nhóm. */
    public static final String GROUPS = "g";
    /** Mở một mảng việc. */
    public static final String AREA = "c";
    /** Bắt đầu một việc. */
    public static final String ACTION = "a";
    /** Chọn một gợi ý. */
    public static final String OPTION = "o";
    /** Bỏ qua ô này. */
    public static final String SKIP = "k";
    /** Bỏ qua mọi ô còn lại. */
    public static final String ENOUGH = "e";
    /** Dừng biểu mẫu. */
    public static final String STOP = "x";
    /** Lưu bản xem trước. */
    public static final String SAVE = "s";
    /** Bỏ bản xem trước. */
    public static final String DISCARD = "d";
    /** Đổi giờ bản xem trước. */
    public static final String RETIME = "t";
    /** Xem lại với dữ liệu mới. */
    public static final String REVIEW = "r";
    /** Hoàn tác lần lưu. */
    public static final String UNDO = "u";
}
