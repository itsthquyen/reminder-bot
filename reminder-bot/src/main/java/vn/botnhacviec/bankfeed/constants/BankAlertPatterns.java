package vn.botnhacviec.bankfeed.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Mẫu tin báo biến động số dư của các ngân hàng, viết trên câu đã bỏ dấu. */
public final class BankAlertPatterns {

    private static final String NUMBER = "(\\d{1,3}(?:[.,]\\d{3})+|\\d{4,})";

    public static final Pattern SPACES = Pattern.compile("\\s+");
    /** Có số tài khoản, dù bị che bớt: “TK 01xxx234”. */
    public static final Pattern ACCOUNT = Pattern.compile("\\b(?:tk|tai khoan)\\b[ :]*[\\dx*]{3,}");
    public static final Pattern BANK_WORDS = Pattern.compile("\\b(?:vnd|gd|ps|sd|sdc|so du|nd|so tien gd)\\b");
    /** Tin có mã dùng một lần thì không đọc gì cả. */
    public static final Pattern SECRET = Pattern.compile("\\b(?:otp|ma xac (?:thuc|nhan|minh)|smart ?otp|mat khau)\\b");
    /** Số dư: không bao giờ là số tiền giao dịch. “SD TK 0123” là tên tài khoản, không phải số dư. */
    public static final Pattern BALANCE = Pattern.compile("\\b(?:so du(?: kha dung| cuoi| hien tai)?|sdkd|sdc|sd)\\b(?! ?tk)[ :]*[+-]? ?[\\d.,]*\\d(?: ?(?:vnd|dong|d)\\b)?");
    public static final Pattern SIGNED = Pattern.compile("(?<![\\d.,/-])([+-]) ?" + NUMBER + "(?![\\d/-])");
    public static final Pattern AFTER_WORD = Pattern.compile("\\b(?:gd|ps|so tien(?: gd)?|phat sinh)\\b[ :]*" + NUMBER);
    public static final Pattern MONEY_OUT = Pattern.compile("\\b(?:ghi no|tru|thanh toan|rut|chuyen di)\\b");
    public static final Pattern MONEY_IN = Pattern.compile("\\b(?:ghi co|cong|nhan|chuyen den)\\b");
    public static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{4}|\\d{2}))?(?!\\d)");
    /** Nội dung đứng sau “ND:”, “Ref”, “GD:” hoặc nằm trong ngoặc, thử lần lượt. */
    public static final List<Pattern> CONTENT = List.of(Pattern.compile("\\b(?:nd|noi dung|mo ta|dien giai)\\b[ :]+(.+)$"), Pattern.compile("\\bref\\b[ .:]*(.+)$"),
            Pattern.compile("\\bgd\\b[ :]+([a-z].+)$"), Pattern.compile("\\(((?!vnd\\b)[a-z][^)]*)\\)(?!:)"));
    public static final Pattern SEPARATORS = Pattern.compile("[.:|;()]+");
    /** Mã giao dịch: chữ dính số, hoặc tên cổng chuyển khoản. */
    public static final Pattern CODE = Pattern.compile("(?iu)(?<!\\S)(?:\\S*\\d\\S*|mbvcb|ibvcb|ibft|ft|vnpay)(?!\\S)");
    public static final int MAX_CONTENT = 60;
    /** Tin cũ hơn chừng này ngày thì coi ngày trong tin là đọc nhầm. */
    public static final int MAX_AGE_DAYS = 60;
    public static final int CENTURY = 2000;

    private BankAlertPatterns() {
    }
}
