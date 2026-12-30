package vn.botnhacviec.personalfile.constants;

/** Giới hạn của tệp cá nhân. */
public final class PersonalFileLimits {

    private PersonalFileLimits() {
    }

    public static final int MAX_FILE_NAME = 150;
    /** Số chữ đọc được giữ lại để tìm kiếm. */
    public static final int MAX_TEXT = 30_000;
    public static final int READER_SECONDS = 60;
    /** Chờ tệp trước đọc xong tối đa bao lâu. */
    public static final int QUEUE_SECONDS = 30;
    public static final int MAX_VOICE_HINT = 800;
    public static final int MAX_READING = 2500;
    public static final int MAX_PDF_PAGES = 80;
    public static final int MAX_ZIP_PARTS = 400;
    /** Chặn tệp nén phình to khi mở. */
    public static final int MAX_UNZIPPED_BYTES = 8_000_000;
    public static final int MAX_AMOUNT_DIGITS = 12;
}
