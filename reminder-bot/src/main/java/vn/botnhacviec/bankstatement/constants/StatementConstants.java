package vn.botnhacviec.bankstatement.constants;

public final class StatementConstants {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    /** Tổng dung lượng sau giải nén, chặn tệp nén độc hại. */
    public static final long MAX_UNZIPPED = 60L * 1024 * 1024;
    public static final int MAX_PARTS = 400;
    public static final int MAX_ROWS = 2000;
    public static final int MAX_COLUMNS = 60;
    /** Dòng tiêu đề nằm trong chừng này dòng đầu; phía trên thường là tên chủ tài khoản. */
    public static final int HEADER_WITHIN = 60;
    public static final int MAX_DESCRIPTION = 500;
    public static final int MAX_MERCHANT = 60;
    /** Ghi tay lệch ngày so với sao kê tối đa bấy nhiêu ngày vẫn coi là có thể trùng. */
    public static final int DUPLICATE_DAYS = 1;
    public static final int PREVIEW_ROWS = 12;
    public static final long MAX_AMOUNT = 100_000_000_000L;

    /** Ngăn tên ngân hàng và ngày bắt đầu trong ngữ cảnh lúc đợi tệp. */
    public static final String SEPARATOR = "|";

    // bước ngữ cảnh
    public static final String WAIT_FILE_STEP = "WAIT_FILE";
    public static final String DRAFT_STEP = "DRAFT";
    public static final String DONE_STEP = "DONE";
    public static final String UNDO_STEP = "UNDO";

    private StatementConstants() {
    }
}
