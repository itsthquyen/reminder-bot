package vn.botnhacviec.sharedlist.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Mẫu câu danh sách chung, viết trên câu đã bỏ dấu. */
public final class SharedListPatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;
    private static final String ME = "(?:em|minh|toi|anh|chi|to|tui)";
    private static final String END = "(?: (?:nha|nhe|a|luon|di|ma|do))*";

    // ---- lập trong nhóm
    public static final Pattern CREATE = Pattern.compile("^(?:(?:tao|lap|mo|lam) )?danh sach(?: (?:do|mon))?( [^:]{2,50})?: ?(.+)$");
    public static final Pattern CREATE_EMPTY = Pattern.compile("^(?:tao|lap|mo|lam) danh sach (.{2,60})$");
    public static final Pattern OPEN_CALL = Pattern.compile("^(?:ca nha|moi nguoi) (?:can |muon )?(?:mua|an|lay) gi (?:thi )?ghi (?:vao day|o day|ra day)$");
    public static final Pattern NEED = Pattern.compile("^(?:ca nha |minh )?can mua ?:? (.+[,;].+)$");
    /** Danh sách về việc khác thì không phải danh sách mua đồ. */
    public static final Pattern OTHER_LIST = Pattern.compile("^(?:thanh vien|lop|khach|viec|nhac|ghi chu|vi|no|chi tieu|the)\\b.*");

    // ---- mở trong chat riêng
    public static final Pattern PRIVATE_OPEN = Pattern.compile("^(?:(?:xem|mo|tao|lap) )?danh sach chung(?: (?:cua nha|cua gia dinh|(?:voi|cung) ([a-z@]\\S*(?: [a-z]+)?)))?(?: ?: ?(.+))?$");

    // ---- thêm, bỏ
    public static final Pattern ADD = Pattern.compile("^them (?:mon )?(.+?)(?: (?:nua|di|vao|voi|vao danh sach(?: chung)?))*$");
    public static final Pattern ADD_TO_LIST = Pattern.compile("^them (.+?) vao danh sach(?: chung)?$");
    public static final Pattern MORE = Pattern.compile("^(.+?) nua" + END + "$");
    public static final Pattern DROP_LAST = Pattern.compile("^(?:a )?(?:thoi[, ]*)?(?:bo|khoi|xoa)(?: mon do| cai do| di)?" + END + "$");
    public static final Pattern DROP = Pattern.compile("^(?:bo|xoa|khoi mua) (?:mon )?(.+?)" + END + "$");
    public static final Pattern DONT_BUY = Pattern.compile("^(.+?) (?:do|te|khong ngon|dat)(?: lam| qua)?[, ]+dung mua(?: nha| nua)?$");
    public static final Pattern HAVE = Pattern.compile("^(?:nha )?co (.+?) roi" + END + "$");
    public static final Pattern RESTORE = Pattern.compile("^(?:khoi phuc|lay lai) (?:mon )?(?:vua (?:xoa|bo)|do|.+)$");
    public static final Pattern HISTORY = Pattern.compile("^(.+?) (?:xoa|bo) (?:mat )?mon cua " + ME + "(?: roi)?$|^ai (?:xoa|bo) .+$");

    // ---- nhận mua, mua xong
    public static final Pattern TAKE = Pattern.compile("^(?:de )?" + ME + " (?:se )?(?:mua|lo|lay|nhan)(?: mon)? (.+?)" + END + "$|^(.+?) (?:de )?" + ME + " (?:lo|mua|lay|nhan)" + END + "$");
    public static final Pattern TAKE_ALL = Pattern.compile("^de " + ME + "(?: (?:mua|lo)(?: het)?)?" + END + "$");
    public static final Pattern GIVE = Pattern.compile("^(?:giao|nho|de)(?: cho)? (.+?) (?:mua|lo|lay) (.+)$");
    public static final Pattern BOUGHT = Pattern.compile("^(?:" + ME + " )?(?:da |cung )?mua (?:duoc )?(.+?) (?:roi|xong)" + END + "$");
    public static final Pattern BOUGHT_LAST = Pattern.compile("^(?:" + ME + " )?(?:da )?mua (?:roi|xong)" + END + "$");
    public static final Pattern AT_HOME = Pattern.compile("^nha " + ME + " (?:co san|co|con) (.+?)(?: roi)?" + END + "$");
    public static final Pattern MY_PART_DONE = Pattern.compile("^(?:" + ME + " )?(?:mua )?xong (?:het )?phan (?:cua )?" + ME + "(?: roi)?$");
    public static final Pattern COST = Pattern.compile("^(?:" + ME + " )?(?:da )?mua (.+?) (?:het |mat )?" + AMOUNT + "$");
    public static final Pattern WITHDRAW = Pattern.compile("^(?:cho )?" + ME + " (?:xin )?rut(?:[, ]+.*)?$");
    public static final Pattern REPLACE = Pattern.compile("^(.+?) (?:khong co|het hang|het roi)[, ]+(?:thay|doi)(?: thanh| bang| qua)? (.+?) (?:duoc )?(?:khong|nhe|nha)$");

    // ---- hỏi
    public static final Pattern WHO_BUYS = Pattern.compile("^ai (?:da )?mua (.+?) chua$|^(.+?) (?:da )?ai mua chua$");
    public static final Pattern WHO_HAS = Pattern.compile("^ai (?:dang )?(?:giu|lo|nhan|phu trach|mua) (.+)$");
    public static final Pattern LEFT = Pattern.compile("^(?:danh sach (?:chung )?)?con (?:thieu |lai )?(?:gi|nhung gi|mon gi|mon nao)(?: nua)?(?: khong)?$|^xem (?:lai )?danh sach(?: chung)?$");
    public static final Pattern PERSON_BOUGHT = Pattern.compile("^(.+?) (?:da )?mua (?:duoc )?(?:nhung )?gi(?: roi)?$");
    public static final Pattern REMIND = Pattern.compile("^nhac (?:may |nhung )?(?:ai|nguoi) chua mua(?: di)?$");
    public static final Pattern TOTAL = Pattern.compile("^tong (?:cong )?(?:het )?bao nhieu(?: tien)?(?:[, ]+chia (?:di|ra|deu))?(?: (\\d{1,2}) nguoi)?$");

    // ---- cả danh sách
    public static final Pattern DUE = Pattern.compile("^han (?:mua )?(?:xong )?(?:la )?(.+)$");
    public static final Pattern SPLIT = Pattern.compile("^chia (?:deu )?(?:cho |ra )?(\\d{1,2}) nguoi$");
    public static final Pattern CLOSE = Pattern.compile("^(?:xong (?:het )?(?:roi)?[, ]*)?(?:dong|ket thuc) danh sach(?: nay| lai| di)?$");
    public static final Pattern DELETE_LIST = Pattern.compile("^.*\\b(?:xoa|huy|bo)\\b.*\\bdanh sach\\b.*$|^.*\\bdanh sach\\b.*\\bxoa (?:no|di)\\b.*$");
    /** “Bỏ sữa khỏi danh sách” là bỏ một món. */
    public static final Pattern DROP_FROM = Pattern.compile("^(?:bo|xoa) (.+?) (?:ra )?khoi danh sach\\b.*$");
    public static final Pattern TO_PRIVATE = Pattern.compile("^(?:cai|mon) nay (?:de |cho |chuyen )?(?:vao |sang )?danh sach rieng(?: cua minh)?(?: thoi)?$");
    public static final Pattern TO_SHARED = Pattern.compile("^cho vao danh sach chung(?:,? chu .*| .*)?$");
    public static final Pattern NOTIFY_ON = Pattern.compile("^bao (?:minh|toi|em) (?:khi|neu) .+ (?:them|mua|doi|bo) (?:mon|do|danh sach|gi)$");
    public static final Pattern NOTIFY_OFF = Pattern.compile("^tat (?:thong bao|bao)(?: danh sach(?: chung)?)?$");
    public static final Pattern INVITE = Pattern.compile("^moi (?:them )?(.+?)(?: vao)?$");
    public static final Pattern REMOVE_MEMBER = Pattern.compile("^(?:bo|cho|xoa) (.+?) ra(?: khoi danh sach)?$");

    // ---- cách nói dài, chỉ xét khi đang nói về danh sách
    private static final String PLEASE = "(?:(?:vui long|lam on|toi can|toi muon|minh can|ban co the|co the|giup toi|giup minh|bot) )*";
    public static final Pattern ADD_LONG = Pattern.compile("^" + PLEASE + "(?:them|bo|cho|ghi) (.+?) vao (?:\\S+ ){0,3}?danh sach\\b.*$");
    public static final Pattern CREATE_LONG = Pattern.compile("^" + PLEASE + "(?:tao|lap|bat dau|chuan bi|luu|lam)(?: cho (?:toi|minh))?(?: mot| cai)*(?: danh sach)(?: (?:mua sam|mua do|tap hoa|di cho))?(?: (?:moi|trong|rong|cho toi|cho minh|khong))*$");
    public static final Pattern QUERY_LONG = Pattern.compile("^(?=.*\\bdanh sach\\b)(?:.*\\b(?:co gi|biet|xem|tim|liet ke|la gi|nhung gi|gi|con lai|bao nhieu|co bat (?:ky|cu)|mo|cac|nhung|cua toi|cua minh)\\b.*)$");

    /** Câu ngắn trong nhóm nhìn giống món nhưng là chuyện trò. */
    public static final Pattern CHAT = Pattern.compile(".*\\b(?:haha|hihi|hehe|chuyen|viec|phan|do|qua|lam|khong|gi|nao|may gio|di dau|bao gio|sao|the|vay|xe|nha moi|anh hom)\\b.*");

    private SharedListPatterns() {
    }
}
