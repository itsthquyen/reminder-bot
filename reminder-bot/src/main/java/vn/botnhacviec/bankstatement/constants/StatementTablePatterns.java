package vn.botnhacviec.bankstatement.constants;

import java.util.regex.Pattern;

/** Dạng ngày và số tiền trong ô sao kê. */
public final class StatementTablePatterns {

    public static final Pattern DAY_FIRST = Pattern.compile("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})\\b.*");
    public static final Pattern YEAR_FIRST = Pattern.compile("^(\\d{4})[/.-](\\d{1,2})[/.-](\\d{1,2}).*");
    public static final Pattern SERIAL_DAY = Pattern.compile("^(\\d{5})(?:[.,]\\d+)?$");
    public static final Pattern GROUPED = Pattern.compile("^\\d{1,3}(?:([.,])\\d{3})(?:\\1\\d{3})*(?:[.,]\\d{1,2})?$");
    public static final Pattern PLAIN = Pattern.compile("^\\d+(?:[.,]\\d+)?(?:[eE]\\+?\\d+)?$");
    public static final Pattern CURRENCY = Pattern.compile("(?i)vnd|vnđ|đ|\\s| ");

    private StatementTablePatterns() {
    }
}
