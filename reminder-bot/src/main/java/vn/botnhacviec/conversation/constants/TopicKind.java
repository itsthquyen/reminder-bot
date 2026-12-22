package vn.botnhacviec.conversation.constants;

/** Chủ đề đang nói, để hiểu “còn hôm qua?”, “mai thì sao”. */
public final class TopicKind {

    public static final String EXPENSE_REPORT = "Q";
    public static final String AGENDA = "A";
    public static final String WEATHER = "W";
    public static final String NEWS = "T";
    public static final String BUDGET = "B";
    public static final String BRIEFING = "G";
    /** Đang chờ số tiền đúng cho khoản vừa ghi sai. */
    public static final String CORRECT_AMOUNT = "X";

    private TopicKind() {
    }
}
