package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;

/** Cách viết số tiền, đọc trên câu đã bỏ dấu trừ UNACCENTED_MILLION. */
public final class MoneyWordPatterns {

    public static final Pattern UNACCENTED_MILLION = Pattern.compile("(?i)(\\d) ?cu\\b(?!\\p{M})");
    public static final String MILLION_WITH_ACCENT = "$1 củ";
    /** 250.000 */
    public static final Pattern GROUPED_NUMBER = Pattern.compile("\\d{1,3}(?:[.,]\\d{3})+");
    /** 250.000 hoặc 250000 */
    public static final Pattern FULL_NUMBER = Pattern.compile("\\d{1,3}(?:[.,]\\d{3})+|[1-9]\\d{3,}");
    public static final Pattern AMOUNT_LEAD = Pattern.compile("^(?:het|tong|tat ca|tong cong|la|khoang|chung|mat)\\s+");
    public static final Pattern AMOUNT_TAIL = Pattern.compile("\\s+(?:thoi|nha|nhe|a)$");

    private MoneyWordPatterns() {
    }
}
