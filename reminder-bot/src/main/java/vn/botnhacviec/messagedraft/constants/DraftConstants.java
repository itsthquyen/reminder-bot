package vn.botnhacviec.messagedraft.constants;

public final class DraftConstants {

    public static final String TEMPLATES = "reference/message-templates.txt";
    public static final int MAX_VARIANTS = 5;
    public static final int MAX_EXTRAS = 5;
    public static final int MAX_LISTED = 5;
    /** Câu đổi giọng luôn ngắn; dài hơn là đang nói chuyện khác. */
    public static final int MAX_TONE_WORDS = 7;
    public static final String TALK_STEP = "TALK";

    private DraftConstants() {
    }
}
