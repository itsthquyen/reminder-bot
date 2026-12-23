package vn.botnhacviec.conversation.constants;

/** Việc vừa làm gần nhất thuộc loại nào. Giữ một chữ cái vì được lưu trong ô nhớ ngữ cảnh. */
public final class RecentKind {

    public static final String REMINDER = "R";
    public static final String EXPENSE = "S";
    public static final String DEBT = "D";
    public static final String NOTE = "N";
    /** Lời nhắc bot vừa gửi. */
    public static final String FIRED_REMINDER = "F";

    private RecentKind() {
    }
}
