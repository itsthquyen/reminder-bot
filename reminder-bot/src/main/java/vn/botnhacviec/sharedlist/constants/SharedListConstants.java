package vn.botnhacviec.sharedlist.constants;

public final class SharedListConstants {

    public static final int MAX_ITEMS = 100;
    public static final int MAX_TITLE = 80;
    /** Tên món dài hơn chừng này tiếng thì là câu nói chuyện. */
    public static final int MAX_WORDS = 5;
    public static final int MAX_NAME = 60;
    public static final int HISTORY_SHOWN = 10;

    /** Đang nói về danh sách; giá trị là mã món vừa nhắc, rỗng nếu chưa có. */
    public static final String TALK_STEP = "TALK";
    public static final String REMOVE_MEMBER_STEP = "REMOVE_MEMBER";
    /** Đang hỏi có bỏ món không; giá trị là mã món. */
    public static final String DROP_STEP = "DROP";

    /** Đang hỏi có đóng cả danh sách không. */
    public static final String CLOSE_STEP = "CLOSE";

    private SharedListConstants() {
    }
}
