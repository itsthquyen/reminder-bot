package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyIntent dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyIntentPatterns {

    /** “cà chua”, “sữa chua” bỏ dấu thì lẫn với “chưa”. */
    public static final Pattern SOUR_FOOD = Pattern.compile("\\b(ca|sua|canh|me|nem|mang|dua|bun|lau) chua\\b");

    /** “tụi nhỏ” bỏ dấu thì lẫn với “nhớ”. */
    public static final Pattern SMALL_ONES = Pattern.compile("\\b(tui|dua|tre|be|con|chau|em) nho\\b");

    public static final Pattern CLOCK = Pattern.compile("\\b(?!(?<=goi |data |mang |nap )[345]g\\b)(\\d{1,2})(?:h|g|:| gio)(\\d{1,2})?\\b");
    public static final Pattern SIGNED = Pattern.compile("^[+-]\\s*(?=\\d)");

    // money
    public static final Pattern MONEY_PATTERN = Pattern.compile("[1-9]\\d{3,7}|\\d{1,3}(?:[.,]\\d{3})+");

    // detect
    public static final Pattern DETECT_PATTERN = Pattern.compile(".*[$€£?=].*");
    public static final Pattern NGAY_MOT_TOI_THU = Pattern.compile(".*\\b(?:ngay mot|toi thu|sang thu|chieu thu)\\b.*");
    public static final Pattern CHIEU_NAY_TOI_DEM = Pattern.compile(".*\\b(?:chieu nay|toi nay|dem nay)\\b.*");
    public static final Pattern NGAY_THANG_NAM_BUOI = Pattern.compile(".*?/\\s*(?:ngay|thang|nam|buoi|lan|gio|suat|cai|chiec)\\b.*");
    public static final Pattern DUOC_HOAN_TIEN_THU = 
            Pattern.compile(".*\\b(?:duoc hoan|hoan tien|thu nhap|nhan lai|duoc cho|duoc tang|duoc tra|duoc gui)\\b.*");
    public static final Pattern TRA_LUONG_CHO_TIEN = 
            Pattern.compile(".*\\b(?:tra luong cho|tra tien|minh tra|toi tra|toi cho|minh cho|chuyen cho|gui cho|cho me|cho bo|chuyen tien cho)\\b.*");
    public static final Pattern THU_BAN = Pattern.compile("^(?:thu|ban) \\d.*");
    public static final Pattern DUOC_CHO_CHUYEN_TANG = Pattern.compile(".*\\bduoc (?:\\S+ )?(?:cho|chuyen|tang|gui)\\b.*");
    public static final Pattern DUOC_NHAN_VE_CONG = Pattern.compile(".*\\b(?:duoc|nhan ve|cong ty tra) \\d.*");

    private static final String GIFT = "(?:li xi|mung(?: cuoi| tuoi| tho| sinh nhat| tan gia| day thang| thoi noi)?|phung(?: vieng| dieu)?|vieng)";
    /** “tụi nhỏ”, “em họ” không phải là mình. */
    private static final String ME = "(?:(?:cho |vo chong |nha |dam cuoi |dam |con |be |con trai |con gai |thang cu |gia dinh )*(?:minh|toi|tui(?! (?:nho|no|kia|con|em|chau|ban|tre)\\b)|tao|to|em(?! (?:ho|gai|trai|ut)\\b))|vo chong em)";
    /** “Lan mừng cưới mình”, “được bà lì xì”: người khác đưa cho mình. */
    public static final Pattern GIFT_TO_ME = Pattern.compile(".+\\b" + GIFT + " " + ME + "\\b.*|.*\\bduoc (?:\\S+ ){0,3}?" + GIFT + "\\b.*|.*\\bnhan (?:duoc )?(?:tien |phong bi )?" + GIFT + "\\b.*");
    /** “Lì xì cháu Bi”, “mừng tuổi bà”: mình đưa cho người khác. “Lì xì đầu năm 200k” thì chưa rõ ai đưa ai. */
    public static final Pattern GIFT_FROM_ME = Pattern.compile("^(?:(?:minh|toi|tui|em|to|vua|moi|da|di|hom qua|hom kia|hom nay|sang nay|trua nay|chieu nay|toi nay|toi qua|nay)[, ]+)*(?:di )?" + GIFT + " (?!dau nam|tet|\\d|duoc|het).+");
    /** “Lì xì 5 cháu mỗi đứa 50k”: số tiền là của một người, chưa phải tổng. */
    public static final Pattern GIFT_EACH = Pattern.compile(".*\\b" + GIFT + "\\b.*\\bmoi (?:dua|nguoi|be|chau|em|nha|dam)\\b.*");

    // cleanLabel
    public static final Pattern HET_NHE_NHA_ROI = 
            Pattern.compile("(?iuU)\\s+(?:hết|het|nhé|nhe|nha|ạ|rồi|roi|nhá|thôi|thoi)(?:\\s+(?:nhé|nhe|nha|ạ))?$");
    public static final Pattern MINH_TOI_TUI_TO = Pattern.compile("(?iuU)^(?:(?:mình|minh|tôi|tui|tớ|t|em|vừa|vua|đã|da|mới|moi)\\s+)+");

    private MoneyIntentPatterns() {
    }
}
