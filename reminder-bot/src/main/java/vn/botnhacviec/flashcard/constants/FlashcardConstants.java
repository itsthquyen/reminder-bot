package vn.botnhacviec.flashcard.constants;

public final class FlashcardConstants {

    public static final int NEW_PER_DAY = 10;
    public static final int MAX_NEW_PER_DAY = 100;
    public static final int MAX_CARDS = 1000;
    public static final int MAX_FRONT = 200;
    public static final int MAX_BACK = 500;
    public static final int MAX_NAME = 100;
    public static final int MAX_PASTED_LINES = 200;
    /** Nghỉ lâu quay lại thì mỗi ngày chỉ ôn chừng này thẻ cũ, phần còn lại giãn sang ngày sau. */
    public static final int MAX_DUE_PER_DAY = 30;
    public static final int LISTED = 100;
    public static final int WEAK_LISTED = 5;

    // bước ngữ cảnh; giá trị của ASKED là "mã thẻ:số thẻ còn lại:chỉ thẻ hay quên:các bộ"
    public static final String ADDED_STEP = "ADDED";
    public static final String ASKED_STEP = "ASKED";
    public static final String DONE_STEP = "DONE";
    public static final String DELETE_STEP = "DELETE";

    private FlashcardConstants() {
    }
}
