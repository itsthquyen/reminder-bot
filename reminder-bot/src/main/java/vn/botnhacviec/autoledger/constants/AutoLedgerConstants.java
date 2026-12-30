package vn.botnhacviec.autoledger.constants;

import java.time.LocalTime;

/** Giờ gửi, khoảng ngày để nhận ra khoản trùng, và mã nút của phần tự ghi sổ. */
public final class AutoLedgerConstants {

    /** Buổi tối gửi một bảng các khoản đã tự ghi, thay vì nhắn từng khoản. */
    public static final LocalTime TABLE_AT = LocalTime.of(21, 0);
    public static final int MAX_LISTED = 10;
    public static final int NUMBERS_PER_ROW = 5;
    public static final int MAX_LABEL = 40;
    public static final int CATEGORIES_PER_ROW = 3;

    /** Người ta hay gõ lại khoản vừa trả trong ngày; sang hôm sau mới gõ thì chỉ dám hỏi. */
    public static final int NEAR_DAYS = 1;
    /** Khoản cố định thường trả sớm hoặc muộn vài ngày. */
    public static final int FIXED_DAYS = 3;
    /** Từ mức này, hai khoản đúng bằng tiền và gần ngày nhau thì coi là một. Nhỏ hơn thì phải giống cả nội dung. */
    public static final long SURE_AMOUNT = 1_000_000L;
    /** Xét ghép khoản gõ tay với khoản tự ghi trong mấy ngày gần đây. */
    public static final int LOOK_BACK_DAYS = 3;
    /** Tên dài hơn thường là cả câu, nhớ lại sẽ không khớp lần sau; ngắn quá thì kéo theo khoản không liên quan. */
    public static final int MAX_LEARNED_WORDS = 4;
    public static final int MIN_LEARNED_LENGTH = 3;
    /** Chữ ngắn hơn không đủ để nói hai khoản cùng một việc. */
    public static final int MIN_SHARED_WORD = 3;

    // nút dưới bảng buổi tối: chữ đầu là việc, sau đó là mã khoản hoặc ngày
    public static final String OPEN = "n";
    public static final String CATEGORIES = "c";
    public static final String SET = "s";
    public static final String DROP = "d";
    public static final String MOVED = "t";
    public static final String MERGE = "m";
    public static final String KEEP_BOTH = "k";
    public static final String BACK = "b";
    public static final String FINE = "o";

    /** Bước ngữ cảnh: vừa gửi bảng buổi tối, giá trị kèm theo là ngày của bảng. */
    public static final String TABLE_STEP = "TABLE";

    private AutoLedgerConstants() {
    }
}
