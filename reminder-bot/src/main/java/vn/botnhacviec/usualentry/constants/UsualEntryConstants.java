package vn.botnhacviec.usualentry.constants;

import java.util.regex.Pattern;

/** Thế nào là khoản quen, và mã nút. */
public final class UsualEntryConstants {

    /** Cùng tên, cùng số tiền, từ bấy nhiêu lần trong bấy nhiêu ngày. */
    public static final int LOOK_BACK_DAYS = 30;
    public static final int TIMES = 3;

    public static final int ON_KEYBOARD = 3;
    public static final int LISTED = 6;
    public static final int YESTERDAY_LISTED = 9;
    /** Nhớ bấy nhiêu nút đã báo, để không báo lại khoản cũ. */
    public static final int TOLD_KEPT = 12;
    /** Tên dài hơn thì nút bị cắt chữ, nên không đưa lên bàn phím. */
    public static final int MAX_BUTTON = 28;
    public static final int WIDE_ROW = 3;
    public static final int NARROW_ROW = 2;
    public static final int SHORT_TEXT = 13;

    public static final long THOUSAND = 1_000L;
    public static final long HUNDRED_THOUSAND = 100_000L;
    public static final long MILLION = 1_000_000L;

    // Phần sau f:usual-entry: của nút. Khoản quen là “u:12”, khoản của một ngày là “d2026-12-30:12”
    public static final String USUAL = "u:";
    public static final String OF_DAY = "d%s:";
    public static final Pattern DATA = Pattern.compile("(u|d(\\d{4}-\\d{2}-\\d{2})):(\\d{1,18})");

    /** Ngăn các chữ trên nút khi cất vào một cột. */
    public static final String SEPARATOR = "\n";

    private UsualEntryConstants() {
    }
}
