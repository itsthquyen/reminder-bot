package vn.botnhacviec.autoledger.constants;

import java.time.LocalTime;

/** Giờ giấc, giới hạn và mã nút của khoản cố định hằng tháng. */
public final class FixedCostConstants {

    /** Tối hôm trước báo một câu, để kịp đổi số tiền. */
    public static final LocalTime TELL_AT = LocalTime.of(19, 0);
    public static final LocalTime TELL_UNTIL = LocalTime.of(23, 0);
    /** Ghi trước 8 giờ, là giờ lời nhắc của hóa đơn kêu; đã ghi rồi thì lời nhắc tự im. */
    public static final LocalTime PAY_AT = LocalTime.of(6, 0);
    public static final int LAST_DAY = 31;
    public static final int MAX_DAY_WORDS = 6;
    public static final int MIN_TITLE = 2;
    public static final int MAX_TITLE = 60;
    public static final long MIN_AMOUNT = 1_000L;
    public static final int BUTTONS_PER_ROW = 2;

    // nút: chữ đầu là việc, sau đó là mã hóa đơn
    public static final String OPEN = "i";
    public static final String ONCE = "o";
    public static final String AMOUNT = "a";
    public static final String SKIP = "k";
    public static final String REMIND_ONLY = "r";
    public static final String AUTO = "y";
    public static final String REMOVE = "x";
    public static final String FINE = "f";
    public static final String LIST = "l";

    /** Bước ngữ cảnh: đang hỏi tự ghi hay chỉ nhắc, giá trị là khoản đang hỏi. */
    public static final String ASK_STEP = "ASK";
    /** Đang hỏi ngày mấy hằng tháng, giá trị là khoản đang hỏi. */
    public static final String DAY_STEP = "DAY";
    /** Đang chờ số tiền riêng cho kỳ tới; giá trị là mã hóa đơn. */
    public static final String ONCE_STEP = "ONCE";
    /** Đang chờ số tiền mới cho mọi tháng sau; giá trị là mã hóa đơn. */
    public static final String AMOUNT_STEP = "AMOUNT";
    /** Vừa tạo hoặc vừa xem một khoản; giá trị là mã hóa đơn. */
    public static final String ITEM_STEP = "ITEM";
    /** Vừa báo trước một khoản mai sẽ ghi: nhắn một số tiền là nói về riêng kỳ đó. */
    public static final String AHEAD_STEP = "AHEAD";
    public static final String LIST_STEP = "LIST";

    private FixedCostConstants() {
    }
}
