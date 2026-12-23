package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ItemEditText dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ItemEditTextPatterns {

    public static final String DELETE_BUTTON = "del:";
    public static final Pattern ASSIGN = Pattern.compile("\\s+la\\s+|\\s*[:=]\\s*");

    // replaceValue
    public static final Pattern LA = Pattern.compile(".*\\s+la\\s+.+");
    public static final Pattern REPLACE_VALUE_PATTERN = Pattern.compile(".*\\d$");
    public static final Pattern DE_GUI_CAT_NAM = Pattern.compile("\\b(?:de|gui|cat|nam) (?:o |tai |trong |tren |duoi )?");
    public static final Pattern TANG = Pattern.compile("\\btang \\S+$");
    public static final Pattern REPLACE_VALUE_PATTERN_2 = Pattern.compile("[a-z]?\\d+");
    public static final Pattern REPLACE_VALUE_PATTERN_3 = Pattern.compile("\\s+\\S+$");
    public static final Pattern MK_MAT_KHAU_PASS = Pattern.compile("^(?:mk|mat khau|pass|sdt|stk|email|sn|sinh nhat|ma cua|so dien thoai) .+");

    // position
    public static final Pattern THU_SO = Pattern.compile("^(thu|so) ");

    private ItemEditTextPatterns() {
    }
}
