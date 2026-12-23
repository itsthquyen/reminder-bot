package vn.botnhacviec.voicereply.constants;

import java.util.regex.Pattern;

/** Mẫu câu bật và chỉnh giọng nói, viết trên câu đã bỏ dấu. */
public final class VoicePatterns {

    public static final Pattern ON = Pattern.compile("^(?:bat|mo) (?:lai )?(?:giong noi|tieng|giong doc|loa)(?: di| len)?$|^(?:doc|noi) cho (?:minh|toi|em) nghe(?: di)?$|^tra loi bang (?:giong noi|tieng|giong)(?: di)?$|^.*\\bnoi bang (?:tieng|giong)(?: di)?$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|ngung|thoi) (?:giong noi|tieng|giong doc|loa|doc)(?: di)?$");
    public static final Pattern OFF_SHORT = Pattern.compile("^tat(?: di)?(?:[, ]+.*)?$");
    public static final Pattern ON_SHORT = Pattern.compile("^bat lai(?: di)?$");
    public static final Pattern READ = Pattern.compile("^(?:.*[, ])?(?:doc|noi|ke)(?: cho (?:minh|toi) nghe)? (.+?)(?: cho (?:minh|toi|em)(?: nghe)?)?(?: di| voi)*$");

    // ---- chỉnh
    public static final Pattern FAST = Pattern.compile("^(?:doc |noi )?nhanh (?:hon|len)(?: chut| ti| xiu)*$");
    public static final Pattern SLOW = Pattern.compile("^(?:doc |noi )?cham (?:lai|hon|thoi)(?: chut| ti| xiu)*$");
    public static final Pattern LOUD = Pattern.compile("^(?:doc |noi )?to (?:hon|len)(?: chut| ti| xiu)*$");
    public static final Pattern QUIET = Pattern.compile("^(?:doc |noi )?(?:nho|khe) (?:thoi|lai|hon)(?: chut| ti| xiu)*$");
    public static final Pattern VOICE = Pattern.compile("^(?:thoi )?(?:doi |lai |chuyen )*(?:sang )?giong (nu|nam|mien nam|mien bac|mien trung)(?: di| nhe)?$");
    public static final Pattern REPLY_ONLY = Pattern.compile("^chi doc khi (?:minh|toi) (?:gui )?(?:tin )?(?:thoai|noi|voice).*$");
    public static final Pattern ALWAYS = Pattern.compile("^(?:luc nao|cau nao|khi nao) cung (?:doc|noi)$");
    public static final Pattern MORNING = Pattern.compile("^sang (?:thi )?doc[, ]+(?:chieu |toi )(?:thi )?(?:nhan chu|gui chu|chu).*$");
    public static final Pattern WITH_TEXT = Pattern.compile("^(?:kem|gui kem|gui) (?:ca )?(?:them )?chu(?: nua| luon)*$");
    public static final Pattern NO_GROUP = Pattern.compile("^(?:o )?trong nhom (?:thi )?(?:dung|khong|khoi) (?:doc|noi)$");
    public static final Pattern SHORT = Pattern.compile("^(?:moi lan )?doc ngan (?:thoi|gon)$");
    public static final Pattern HIDE_AMOUNT = Pattern.compile("^(?:dung|khong|khoi) doc (?:so tien|tien)$");

    // ---- cách nói dài, chỉ xét khi đang nói về giọng đọc
    private static final String SOUND = "(?:am luong|am thanh|tieng|loa|volume|giong)";
    public static final Pattern LOUDER = Pattern.compile("^.*\\b(?:tang|mo to|mo lon|lon hon|to hon|to len|cao hon|them)\\b.*" + SOUND + ".*$|^.*" + SOUND + ".*\\b(?:to hon|to len|lon hon|cao hon)\\b.*$|^.*\\b(?:noi|tra loi|doc)\\b.*\\bto (?:hon|len)\\b.*$|^tang len$|^bo tat tieng$");
    public static final Pattern SOFTER = Pattern.compile("^.*\\b(?:giam|ha|van nho|nho hon|cho nho)\\b.*" + SOUND + ".*$|^.*\\b(?:noi|doc)\\b.*\\bnho (?:hon|lai)\\b.*$|^yen tinh hon$");
    public static final Pattern MUTED = Pattern.compile("^.*\\btat\\b.*" + SOUND + "(?!.*\\btram\\b).*$|^.*\\b(?:im lang|yen lang)\\b(?: (?:di|trong|cho toi|cho den|nhe)\\b.*)?$|^.*" + SOUND + ".*\\bve khong$");

    // ---- hỏi
    public static final Pattern STATUS = Pattern.compile("^(?:giong noi )?dang (?:bat|tat)(?: hay (?:tat|bat))?(?: khong| a)?$");
    public static final Pattern QUALITY = Pattern.compile("^giong (?:nghe )?(?:nhu|giong) (?:may|robot).*$");
    public static final Pattern PRIVACY = Pattern.compile("^co (?:gui ra ngoai|ai nghe (?:duoc|thay)) (?:khong|ko)$");
    public static final Pattern SAVE = Pattern.compile("^luu (?:file |tep )?(?:tieng|giong|am thanh|voice)(?: lai)? (?:duoc )?(?:khong|ko)$");

    // ---- khi đang nghe
    public static final Pattern MORE = Pattern.compile("^(?:the )?con (.+?)(?: thi sao)?$");
    public static final Pattern STOP = Pattern.compile("^(?:dung|ngung|im|thoi)(?: lai| di| doc| du roi)*$|^du roi$");
    public static final Pattern CONTINUE = Pattern.compile("^doc tiep(?: di)?$");
    public static final Pattern REPEAT = Pattern.compile("^doc lai(?: di| lan nua)*$");
    public static final Pattern REPEAT_LAST = Pattern.compile("^doc lai (?:cau|doan) cuoi$");
    public static final Pattern REPEAT_ALL = Pattern.compile("^doc (?:het )?(?:lai )?tu dau$");
    public static final Pattern NOT_HEARD = Pattern.compile("^(?:minh |toi )?(?:khong|chua) nghe (?:ro|kip|thay)(?: gi)?$");
    public static final Pattern SKIP = Pattern.compile("^bo qua (?:phan|doan) (?:do|nay)$");
    public static final Pattern AS_TEXT = Pattern.compile("^(?:gui|nhan) (?:bang )?chu(?: cai do)?(?: thoi)?$");
    public static final Pattern EVERY_DAY = Pattern.compile("^moi (?:sang|ngay|toi|trua) (.+?) doc (?:nhu vay|nhu the|cai nay|giup minh)$");
    public static final Pattern FIRST_DONE = Pattern.compile("^viec (?:dau tien|dau|thu nhat) (?:xong|lam xong)(?: roi)?$");

    // ---- nội dung không đọc thành tiếng
    public static final Pattern SENSITIVE = Pattern.compile(".*\\b(?:mat khau|pass|password|ma pin|otp|so tai khoan|so the|can cuoc|cccd)\\b.*");
    public static final Pattern LOCKED = Pattern.compile(".*\\bghi chu (?:khoa|bi khoa|rieng tu)\\b.*");
    public static final Pattern OTHER_LANGUAGE = Pattern.compile("^doc bang tieng (?!viet).+$");

    // ---- chuẩn bị chữ để đọc
    public static final Pattern URL = Pattern.compile("https?://\\S+");
    public static final Pattern MONEY = Pattern.compile("([-−])?(\\d{1,3}(?:\\.\\d{3})+|\\d+) ?(?:đ|VND)(?![\\p{L}])");
    public static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?(?!\\d)");
    public static final Pattern TIME = Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)");
    public static final Pattern PERCENT = Pattern.compile("(\\d+)(?:[.,](\\d+))? ?%");
    public static final Pattern DEGREE = Pattern.compile("(-?\\d+)(?:[.,]\\d+)? ?°C?");
    public static final Pattern GROUPED = Pattern.compile("\\d{1,3}(?:\\.\\d{3})+(?!\\d)");
    public static final Pattern NUMBER = Pattern.compile("(?<![\\p{L}\\d])\\d{1,12}(?![\\p{L}\\d])");
    /** Biểu tượng, gạch đầu dòng và ngoặc: đọc lên nghe rất lạ. */
    public static final Pattern SYMBOLS = Pattern.compile("[\\p{So}\\p{Sk}\\p{Cs}\\uFE0F\\u200D•·▫☐☑#*_“”\"()\\[\\]<>|]+");
    public static final Pattern LINE_END = Pattern.compile("\\s*\\n+\\s*");
    public static final Pattern SPACES = Pattern.compile("[ \\t]+");
    public static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+");

    private VoicePatterns() {
    }
}
