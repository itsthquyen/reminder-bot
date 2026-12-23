package vn.botnhacviec.nag.constants;

/** Mặc định của nhắc tới khi xong. */
public final class NagConstants {

    public static final int EVERY_MINUTES = 10;
    public static final int MAX_TIMES = 6;
    public static final int MIN_MINUTES = 1;
    public static final int MAX_MINUTES = 24 * 60;
    /** “tí nữa” là bao lâu khi người dùng không nói rõ. */
    public static final int VAGUE_SNOOZE_MINUTES = 15;
    /** Mỗi vòng quét gửi tối đa bao nhiêu lời nhắc. */
    public static final int BATCH_SIZE = 50;

    private NagConstants() {
    }
}
