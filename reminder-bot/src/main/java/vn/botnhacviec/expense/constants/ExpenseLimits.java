package vn.botnhacviec.expense.constants;

/** Giới hạn của sổ thu chi. */
public final class ExpenseLimits {
    /** Hóa đơn cũ hơn thì coi như đọc sai ngày. */
    public static final int RECEIPT_DAYS = 366;
    /** Tên nơi bán nằm trong mấy dòng đầu. */
    public static final int RECEIPT_HEADER_LINES = 4;


    private ExpenseLimits() {
    }

    public static final int EXPORTS_PER_MINUTE = 10;
    public static final int MAX_REPORT_MONTHS = 12;
    public static final int MAX_BATCH = 20;
    public static final int MAX_BATCH_REPLY = 3300;
    public static final int MAX_SHARED_PEOPLE = 15;
    public static final int MAX_TRIP_NAME = 100;
    public static final int TRIPS_SHOWN = 25;
    public static final int MAX_REPLY = 3200;
    public static final int MAX_REPORT = 3500;
    public static final int MAX_SHARED_LABEL = 150;
    public static final int MAX_PERSON_NAME = 60;
    public static final int MAX_AI_TEXT = 800;
    public static final int MAX_AI_ENTRIES = 12;
    public static final int MAX_AI_REPLY = 5_000;
    public static final int MAX_AI_LABEL = 80;
}
