package vn.botnhacviec.healthmetric.constants;

import java.util.regex.Pattern;

/** Mẫu câu ghi và hỏi số đo, viết trên câu đã bỏ dấu. */
public final class HealthPatterns {

    private static final String NUMBER = "(\\d{1,3}(?:[.,]\\d{1,2})?)";
    private static final String KG = "(?:kg|ki|ky|ki lo|kilogam|can)";
    private static final String AMOUNT = "(\\d+(?:[.,]\\d+)?|mot|hai|ba|nua) ?(ml|l|lit|coc|ly|cup|chai|binh)(?: (ruoi))?";
    private static final String PERSON = "(me|bo|ba|ma|ong|con|be|vo|chong|anh|chi|em)";

    // ---- ghi
    public static final Pattern WEIGHT = Pattern.compile("^(?:sang |toi |chieu |tuan sau )?(?:nay |hom nay |hom qua )?(?:minh |toi )?(?:can nang|can(?: duoc| nang)?|nang)(?: cua " + PERSON + ")?(?: la| duoc| con| len| xuong)? ?" + NUMBER + " ?" + KG + "?$|^(?:hom qua|hom nay|nay|sang nay)(?: la)? " + NUMBER + " ?" + KG + "$");
    public static final Pattern TWO_WEIGHTS = Pattern.compile("^hom qua " + NUMBER + " ?" + KG + "[, ]+(?:hom )?nay " + NUMBER + " ?" + KG + "$");
    public static final Pattern PRESSURE = Pattern.compile("^(?:(?:sang|trua|chieu|toi)(?: nay)? )?(?:minh |toi )?(?:do )?(?:lai )?(?:(?:huyet ap|ha)(?: cua " + PERSON + ")?(?: la| duoc)?|do(?: lai)?(?: duoc)?|duoc) (\\d{2,3})[/ ](\\d{2,3})$");
    public static final Pattern HEART_RATE = Pattern.compile("^(?:nhip tim|mach)(?: cua " + PERSON + ")?(?: la| duoc)? (\\d{2,3})(?: nhip)?$");
    public static final Pattern WATER = Pattern.compile("^(?:minh |toi )?(?:vua |moi |da )?uong (?:them |duoc )?" + AMOUNT + "(?: nuoc)?(?: nua)?$");
    public static final Pattern MORE_WATER = Pattern.compile("^(?:them )?" + AMOUNT + "(?: nuoc)?(?: nua)?$");
    public static final Pattern DRANK = Pattern.compile("^(?:minh |toi )?(?:vua |moi |da )?uong(?: nuoc)? roi$");
    public static final Pattern BARE_WEIGHT = Pattern.compile("^(?:hom qua |hom nay |nay |chieu |sang )?(?:la |can )?" + NUMBER + " ?" + KG + "$");
    public static final Pattern YESTERDAY = Pattern.compile(".*\\bhom qua\\b.*");

    // ---- chỉnh số vừa ghi
    public static final Pattern CORRECT = Pattern.compile("^(?:a )?nham[, ]+(?:la )?(\\d{2,3}/\\d{2,3}|\\d{1,3}(?:[.,]\\d{1,2})?) ?" + KG + "?(?: moi dung)?$");
    public static final Pattern IN_KG = Pattern.compile(".*\\d ?(?:kg|ki|ky)\\b.*");
    public static final Pattern OF_PERSON = Pattern.compile("^(?:cai|so) (?:do|nay) (?:la )?cua (.+)$");
    public static final Pattern MEASURED_AT = Pattern.compile("^do (?:luc|hoi) (.+)$");
    public static final Pattern DELETE = Pattern.compile("^xoa (?:so|cai|lan) (?:vua ghi|vua roi|nay|do)$");
    public static final Pattern DOCTOR = Pattern.compile("^(?:vay |the )?(?:co )?(?:cao|thap|sao|binh thuong|nguy hiem|on)(?: qua)? (?:khong|ko)$|^(?:vay |the )co sao khong$");

    // ---- hỏi
    public static final Pattern MONTH = Pattern.compile("^thang nay (?:the nao|sao|ra sao)$|^(?:can nang|huyet ap|nhip tim) (?:cua (?:minh|toi) )?(?:thang nay|gan day|dao nay|may hom nay)(?: (?:the nao|sao|ra sao))?$");
    public static final Pattern PREVIOUS_MONTH = Pattern.compile("^(?:the |con )*thang truoc(?: thi sao)?$");
    public static final Pattern TREND = Pattern.compile("^(?:dang )?(?:tang hay giam|len hay xuong)$");
    public static final Pattern HIGHEST = Pattern.compile("^(?:cao|thap) nhat (?:la )?bao nhieu$");
    public static final Pattern WEEK_AVERAGE = Pattern.compile("^trung binh tuan nay(?: bao nhieu| la bao nhieu)?$");
    public static final Pattern LAST = Pattern.compile("^lan (?:gan nhat|cuoi)(?: do)?(?: la)? (?:khi nao|luc nao|bao nhieu|hom nao)$");
    public static final Pattern LAST_WEEK = Pattern.compile("^(?:hoi )?tuan truoc (?:bao nhieu|la bao nhieu|the nao)$");
    public static final Pattern CHART = Pattern.compile("^ve bieu do(?: di| xem)?$");
    public static final Pattern PERSON_REPORT = Pattern.compile("^(?:cua|con cua) " + PERSON + "(?: thi sao)?$");
    public static final Pattern EXPORT = Pattern.compile("^xuat ra(?: file)?(?: de)? gui bac si$|^(?:xuat|in) so do$");
    public static final Pattern KG_LEFT = Pattern.compile("^con bao nhieu (?:kg|ki|ky)(?: nua)?$");
    public static final Pattern WEIGHT_GOAL = Pattern.compile("^(?:dat )?muc tieu(?: can nang)?(?: la| xuong| len| giam con| giam xuong| tang len)? ?" + NUMBER + " ?" + KG + "$");

    // ---- nước
    public static final Pattern WATER_GOAL = Pattern.compile("^(?:dat )?muc tieu (?:(?:moi |mot |hang )?ngay )?uong " + AMOUNT + "(?: nuoc)?(?: (?:moi|mot|1) ngay)?$|^(?:nang|tang|giam|ha)(?: len| xuong)? " + AMOUNT + "$");
    public static final Pattern WATER_TRACK = Pattern.compile("^theo doi uong nuoc(?: giup| ho)?(?: minh)?$");
    public static final Pattern WATER_REMIND = Pattern.compile("^nhac (?:minh |toi )?uong nuoc (?:moi|cu) (\\d|mot|hai|ba) (?:tieng|gio)(?: mot lan)?$");
    public static final Pattern WATER_TODAY = Pattern.compile("^hom nay (?:minh )?(?:uong )?(?:duoc )?(?:may|bao nhieu) (?:ly|coc|nuoc|lit)(?: roi)?$|^hom nay (?:minh )?uong (?:du nuoc chua|duoc bao nhieu)$");
    public static final Pattern WATER_LEFT = Pattern.compile("^con thieu bao nhieu(?: nuoc| nua)?$");
    public static final Pattern CUP = Pattern.compile("^(?:coc|ly|chai) (?:cua )?(?:minh |toi )?(?:la )?(\\d{2,4}) ?ml$");
    public static final Pattern QUIET = Pattern.compile("^(?:toi|dem|buoi toi) (?:dung|khoi|thoi) nhac(?: nua)?$");
    public static final Pattern REMIND_OFF = Pattern.compile("^(?:tat|bo|dung) nhac uong nuoc$");
    public static final Pattern MONEY_OR_WEIGHT = Pattern.compile("^\\d{2,3}k$");

    private HealthPatterns() {
    }
}
