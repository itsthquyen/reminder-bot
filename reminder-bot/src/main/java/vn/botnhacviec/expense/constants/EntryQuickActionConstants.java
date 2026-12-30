package vn.botnhacviec.expense.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Mã nút dưới khoản vừa ghi: entry:việc:mã khoản:phiên bản[:nhóm]. */
public final class EntryQuickActionConstants {

    public static final String PREFIX = "entry:";
    public static final String PICK = "cat";
    public static final String ALL = "all";
    public static final String SET = "set";
    public static final String UNDO = "undo";
    public static final String KEEP = "keep";
    public static final Pattern DATA = Pattern.compile("entry:(cat|all|set|undo|keep):(\\d{1,18}):(\\d{1,18})(?::(\\d{1,2}))?");

    /** Tin báo đã ghi đúng một khoản. */
    public static final Pattern SAVED_ONE = Pattern.compile("(?s)^(?:" + ExpenseConversationMessages.DA_GHI_KHOAN_CHI + "|"
            + ExpenseConversationMessages.DA_GHI_KHOAN_THU + ")\\d+ .*");
    public static final List<String> COMMON = List.of("Ăn uống", "Đi lại", "Mua sắm", "Sinh hoạt");
    public static final int COMMON_PER_ROW = 2;
    public static final int ALL_PER_ROW = 3;
    /** Tên dài hơn thường là cả câu, nhớ lại sẽ không khớp lần sau. */
    public static final int MAX_LEARNED_WORDS = 4;
    /** Tên quá ngắn như “ăn” sẽ kéo theo nhiều khoản không liên quan. */
    public static final int MIN_LEARNED_LENGTH = 3;

    private EntryQuickActionConstants() {
    }
}
