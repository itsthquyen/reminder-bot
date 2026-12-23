package vn.botnhacviec.messagedraft.constants;

/** Loại tin bot biết soạn; mã trùng với tên mục trong message-templates.txt. */
public enum DraftKind {
    LEAVE("leave"), LATE("late"), WISH("wish"), THANKS("thanks"), DEBT("debt"), REFUSE("refuse"), FAVOR("favor"),
    /** Tin tự do, nội dung do người dùng nói. */
    NOTE("note");

    private final String code;

    DraftKind(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
