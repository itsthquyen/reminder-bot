package vn.botnhacviec.nag.constants;

import java.util.regex.Pattern;

/** Mẫu câu nhắc tới khi xong, viết trên câu đã bỏ dấu. */
public final class NagPatterns {
    public static final Pattern ADD_TIMED = Pattern.compile("^them (.{2,100} luc \\d{1,2}(?:[h:]\\d{0,2}| gio)(?: .*)?)$");
    public static final String ADDED_TIMED = "Đã thêm lịch %s · %s.";

    private static final String INSIST = "(?:nhac (?:dai|hoai|lien tuc|suot|tiep)|nhac (?:toi|den) (?:khi|luc)(?: nao)?(?: minh| toi| em)?(?: lam| bam)? xong|nhac cho (?:toi|den) khi (?:minh |toi )?(?:lam |bam )?xong)";

    /** Cụm bật nhắc dai nằm trong câu đặt lịch, bỏ đi thì còn lại câu đặt lịch thường. */
    public static final Pattern INSIST_PHRASE = Pattern.compile(
            "[, ]*(?:dat |bat )?" + INSIST + "(?: cho)?(?: toi khi (?:minh |toi )?xong)?(?: thi thoi)?(?: moi (\\d{1,3}) phut)?(?: den khi xong| toi khi xong)?\\s*[:,]?\\s*");
    public static final Pattern HAS_INSIST = Pattern.compile(".*\\b" + INSIST + "\\b.*");
    public static final Pattern NOT_A_REQUEST = Pattern.compile("^.*\\b(?:la gi|nao|bao gio|may gio)$|^(?:sep|me|bo|vo|chong|thang|con|co|thay|ban(?! dem)|no|ong|ba|chi|anh) .*\\bnhac (?:hoai|dai)\\b.*|^ghi(?: lai| chu)?\\b.*|.*\\b(?:day|mua) dai\\b.*");

    public static final Pattern TURN_ON = Pattern.compile("^(?:cai (?:nay|do) quan trong.*|.*\\bhay quen lam(?:[ ,]+(?:nen |thi |ma |cu |nho )*nhac\\b.*|(?:[ ,]+(?:nhe|nha|a|do|day))*)|.*\\bchua thay (?:minh|toi) tra loi thi nhac tiep\\b.*|.*\\bnhac lai mot lan\\b.*|.*\\bgoi toi tap\\b.*"
            + "|.*\\b(?:khong de y|quen) thi reo tiep\\b.*|(?:dung|khong) cho (?:minh|toi) lo di\\b.*|bam (?:minh|toi) toi cung\\b.*|(?:cu |nhac |lai |lien tuc )*(?:moi )?\\d{1,3} phut (?:nhac|mot lan|1 lan|lai|den khi xong|toi khi xong)\\b.*)$");
    public static final Pattern EVERY = Pattern.compile("\\b(\\d{1,3}) ?(?:phut|p)\\b");
    public static final Pattern EVERY_ONLY = Pattern.compile("^(?:cu )?(\\d{1,3}) ?(?:phut|p)(?: nhac)?(?: lai)? (?:mot|1) lan(?: thoi)?$");
    /** Khoảng cách giữa hai lần nhắc, phải bỏ khỏi câu trước khi đọc giờ của lịch. “15 phút nữa” không thuộc loại này. */
    public static final Pattern INTERVAL_PHRASE = Pattern.compile(",? ?(?:(?:cu|cach|moi|lap lai) )+(\\d{1,3}) ?(?:phut|p)\\b(?: (?:nhac )?(?:mot|1) lan)?|,? ?\\b(\\d{1,3}) ?(?:phut|p) (?:nhac )?(?:mot|1) lan\\b");
    public static final Pattern MAX_TIMES = Pattern.compile("\\btoi da (\\d{1,2}) lan\\b");
    /** Còn giờ giấc trong câu thì là đặt lịch mới, không phải bật cho lịch cũ. */
    public static final Pattern HAS_TIME = Pattern.compile(".*(?:\\d|\\b(?:mai|mot|kia|sang|trua|chieu|toi nay|thu|chu nhat|ruoi)\\b).*");
    public static final Pattern LIMIT_PHRASE = Pattern.compile("(?:,? ?nhung)? ?toi da \\d{1,2} lan(?: thoi)?");
    public static final Pattern BOTH = Pattern.compile(".*\\b(?:ca hai|hai cai|tat ca)\\b.*");
    public static final Pattern ITEM_MENTION = Pattern.compile("^(?:(?:doi|chuyen) (?:qua|sang) )?(?:cai|viec|lich|vu) (.+?) (?:cung |moi can )?nhac dai(?: luon)?$|^(?:tat|bo|thoi) nhac dai (?:cai |viec |lich )?(.+)$");

    public static final Pattern TURN_OFF = Pattern.compile("^(?:thoi |a |ma )*(?:(?:tat|bo|dung|thoi|khoi|khong can) nhac dai.*|(?:dung|thoi|ngung|khoi)(?: dung)? nhac(?: nua| cai nay| lai| vu nay)*|nhac mot lan (?:du|thoi|la du).*)$");

    public static final Pattern DEFAULT_ON = Pattern.compile("^(?:tu (?:gio|nay)(?: tro di)?,? )?(?:viec|lich|cai) (?:nao|gi) cung nhac dai$|^(?:bat )?nhac dai mac dinh$");
    public static final Pattern DEFAULT_OFF = Pattern.compile("^(?:tat|bo|thoi) nhac dai mac dinh$");
    public static final Pattern DEFAULT_MINUTES = Pattern.compile("^mac dinh (?:nhac lai )?(?:sau |moi )?(\\d{1,3}) phut$");
    public static final Pattern QUIET_NIGHT = Pattern.compile("^(?:ban dem|buoi toi|dem|toi khuya)(?: thi)? (?:dung|khong|khoi) nhac(?: dai| lai)?$");
    public static final Pattern STATUS = Pattern.compile("^(?:cai|viec|lich) (?:nao|gi) (?:dang )?(?:bat |duoc )?nhac dai$|^(?:nhac )?may lan roi(?: ma (?:minh|toi) chua lam)?$|^da nhac may lan$");

    public static final Pattern DONE = Pattern.compile("^(?:ok |oke |da )?(?:xong|lam xong|xong xuoi|hoan thanh|lam roi)(?: xuoi| roi| het)*$|^(?:roi[, ]*)+(?:lam roi|xong roi|xong)?$|^thoi xong roi$");
    public static final Pattern DONE_ITEM = Pattern.compile("^(?:da|vua|moi) (.+?)(?: xong| roi)*$");
    public static final Pattern SNOOZE = Pattern.compile("^(?:(?:chua|khoan|dang lam do|doi)(?: xong| da| ti)?[, ]*)*(?:doi |cho |them )?(\\d{1,3}) (?:phut|p)(?: nua)?(?: hoi lai| nhac lai| nhac| di)*$");
    public static final Pattern SNOOZE_VAGUE = Pattern.compile("^(?:chua,? |khoan(?: da)?,? )*(?:ti|lat|chut|xiu)(?: nua| xiu)*(?: nhac)?(?: lai)?$|^khoan da$");
    public static final Pattern NOT_DONE = Pattern.compile("^chua(?: xong| lam)?$");
    public static final Pattern ANNOYED = Pattern.compile("^biet roi\\b.*|^im (?:di|lang)\\b.*");
    public static final Pattern TOO_OFTEN = Pattern.compile("^nhac it(?: thoi| lai)?\\b.*|.*\\bon qua\\b.*");
    public static final Pattern DROP_TODAY = Pattern.compile("^(?:hom nay |thoi )?khong (.+?) nua,? (?:bo di|huy di|thoi)$");
    public static final Pattern TOMORROW = Pattern.compile("^(?:thoi )?de mai(?: lam| tinh)?$");

    /** “7h mai báo mình đón con”: việc là “đón con”. Đọc trên câu còn dấu. */
    public static final Pattern TELL_ME = Pattern.compile("(?iuU)^(?:báo|bao|kêu|keu|gọi|goi)(?: cho)? (?:mình|minh|tôi|toi|tui|em) (?=\\S)");

    public static final Pattern ABOUT_INSIST = Pattern.compile(".*\\b(?:dai|hoai|lien tuc|toi khi|den khi|don dap)\\b.*");
    /** “15 phút nữa nhắc tiếp”, “mai nhắc tiếp nhé” là hoãn, không phải bật nhắc tới khi xong. */
    public static final Pattern LATER = Pattern.compile("^(?:lat |ti |teo |chut )?.*\\b(?:nua|mai|mot|chieu|toi|sang|trua|\\d{1,2} ?(?:h|gio))\\b.* nhac (?:tiep|lai)$");

    private NagPatterns() {
    }
}
