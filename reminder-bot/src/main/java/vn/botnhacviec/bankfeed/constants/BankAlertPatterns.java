package vn.botnhacviec.bankfeed.constants;

import java.util.List;
import java.util.regex.Pattern;

/** Mẫu tin báo biến động số dư của các ngân hàng, viết trên câu đã bỏ dấu. */
public final class BankAlertPatterns {

    private static final String NUMBER = "(\\d{1,3}(?:[.,]\\d{3})+|\\d{4,})";

    public static final Pattern SPACES = Pattern.compile("\\s+");
    /** Có số tài khoản, dù bị che bớt: “TK 01xxx234”, “TK VCB 0123456789”. */
    public static final Pattern ACCOUNT = Pattern.compile("\\b(?:tk|tai khoan|account|acct)\\b(?: (?:[a-z]*(?:bank|cb)|bidv|vib|shb|msb|mb|thanh toan|so))?[ :]*[\\dx*]{3,}");
    public static final Pattern BANK_WORDS = Pattern.compile("\\b(?:vnd|gd|ps|sd|sdc|so du|nd|so tien gd)\\b");
    /** Tin có mã dùng một lần thì không đọc gì cả. */
    public static final Pattern SECRET = Pattern.compile("\\b(?:otp|ma xac (?:thuc|nhan|minh)|smart ?otp|mat khau)\\b");
    /** Số dư: không bao giờ là số tiền giao dịch. “SD TK 0123” là tên tài khoản, không phải số dư. */
    public static final Pattern BALANCE = Pattern.compile("\\b(?:so du(?: kha dung| cuoi| hien tai)?|(?:available )?balance|sdkd|sdc|sd)\\b(?! ?tk)[ :]*(?:vnd ?)?[+-]? ?[\\d.,]*\\d(?: ?(?:vnd|dong|d)\\b)?");
    public static final Pattern SIGNED = Pattern.compile("(?<![\\d.,/-])([+-]) ?(?:vnd ?)?" + NUMBER + "(?![\\d/-])");
    public static final Pattern AFTER_WORD = Pattern.compile("\\b(?:gd|ps|so tien(?: gd)?|phat sinh|(?:da |bi |vua )?(?:giam|tang))\\b[ :]*" + NUMBER);
    /** “Thẻ VCB Visa x1234 chi tiêu 52,000 VND tại …”. */
    public static final Pattern CARD = Pattern.compile("\\bthe(?: [a-z]+){0,4}[ :]*(?:[*x.]+ ?)?\\d{4}\\b|\\bthe(?: [a-z]+){0,4}[ :]*\\d+[*x.]+\\d{3,4}\\b");
    public static final Pattern CARD_SPENT = Pattern.compile("\\b(?:chi tieu|thanh toan|giao dich|mua hang|gd)\\b[a-z :]{0,30}" + NUMBER + " ?(?:vnd|dong|d)\\b");
    public static final Pattern PROMOTION = Pattern.compile("\\b(?:khuyen mai|uu dai|giam gia|mien phi|qc|quang cao|co hoi|trung thuong|dang ky ngay|hoan toi)\\b");
    public static final Pattern CARD_PLACE = Pattern.compile("\\b(?:tai|o)\\b[ :]+([a-z0-9].{1,60}?)(?= luc\\b| ngay\\b| vao\\b|[.,;|(]|$)");
    /** Giờ giao dịch: 12:34, 12:34:56, 12h34. */
    public static final Pattern CLOCK = Pattern.compile("(?<![\\d:.,])([01]?\\d|2[0-3])[:h]([0-5]\\d)(?![\\d.,])");
    public static final Pattern MONEY_OUT = Pattern.compile("\\b(?:ghi no|tru|thanh toan|rut|chuyen di|giam)\\b");
    public static final Pattern MONEY_IN = Pattern.compile("\\b(?:ghi co|cong|nhan|chuyen den|tang)\\b");
    public static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{4}|\\d{2}))?(?!\\d)");
    /** Nội dung đứng sau “ND:”, “Ref”, “GD:” hoặc nằm trong ngoặc, thử lần lượt. */
    public static final List<Pattern> CONTENT = List.of(Pattern.compile("\\b(?:nd|noi dung|mo ta|dien giai)\\b[ :]+(.+)$"), Pattern.compile("\\bref\\b[ .:]*(.+)$"),
            Pattern.compile("\\bgd\\b[ :]+([a-z].+)$"), Pattern.compile("\\(((?!vnd\\b)[a-z][^)]*)\\)(?!:)"));
    public static final Pattern SEPARATORS = Pattern.compile("[.:|;()]+");
    /** Mã giao dịch: chữ dính số, hoặc tên cổng chuyển khoản. */
    public static final Pattern CODE = Pattern.compile("(?iu)(?<!\\S)(?:\\S*\\d\\S*|mbvcb|ibvcb|ibft|ft|vnpay)(?!\\S)");
    public static final int MAX_CONTENT = 60;
    /** Chỉ nhớ mấy số cuối của tài khoản, đủ để phân biệt hai tài khoản của một người. */
    public static final int ACCOUNT_TAIL = 3;
    public static final int MINUTES_PER_HOUR = 60;
    /** Dài hơn thì không phải số dư mà là mã giao dịch dính vào. */
    public static final int MAX_DIGITS = 15;
    public static final Pattern NOT_DIGITS = Pattern.compile("\\D+");
    public static final Pattern HAS_WORDS = Pattern.compile("[a-z]{3,}.*[a-z]{2,}|[a-z]{4,}");
    /** Tin cũ hơn chừng này ngày thì coi ngày trong tin là đọc nhầm. */
    public static final int MAX_AGE_DAYS = 60;
    public static final int CENTURY = 2000;

    private BankAlertPatterns() {
    }
}
