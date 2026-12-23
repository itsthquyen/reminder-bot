package vn.botnhacviec.journal.constants;

public final class JournalConstants {

    public static final String PROMPTS = "reference/journal-prompts.txt";
    /** Trả lời trong bấy nhiêu giờ sau khi hỏi thì tính là nhật ký. */
    public static final int ANSWER_HOURS = 3;
    /** Bỏ qua chừng này lần liền thì thôi hỏi. */
    public static final int MAX_SKIPPED = 7;
    public static final int ASK_WINDOW_MINUTES = 90;
    public static final int MAX_LENGTH = 4000;
    public static final int MAX_LISTED = 31;
    public static final int PREVIEW_LENGTH = 120;

    // bước ngữ cảnh, giá trị kèm theo là ngày của trang đang nói tới
    public static final String ASKED_STEP = "ASKED";
    public static final String WROTE_STEP = "WROTE";
    public static final String SHOWN_STEP = "SHOWN";
    public static final String DELETE_STEP = "DELETE";
    public static final String CLEAR_STEP = "CLEAR";

    private JournalConstants() {
    }
}
