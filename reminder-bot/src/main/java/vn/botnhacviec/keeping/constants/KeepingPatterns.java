package vn.botnhacviec.keeping.constants;

import java.util.regex.Pattern;

/** Mẫu câu cất đồ và hỏi chỗ để, viết trên câu đã bỏ dấu. */
public final class KeepingPatterns {

    /** Chỗ để đồ trong nhà; “ở” chỉ được hiểu là cất đồ khi đi với các từ này. */
    private static final String SPOT = "(?:ngan(?: keo)?|ket(?: sat)?|tu|hop|ke|gam|cop|vali|va li|balo|ba lo|tui|ban|phong|goc|nga|tren|duoi|trong|gac|kho|bep|gia|nha (?:me|bo|ba|ong|ngoai|noi|anh|chi|co|chu|di)|dau giuong|canh|sau|noc)\\b";
    private static final String LEAD = "(?:(?:minh|toi|em|vua|moi|da|nho(?: giup| ho| gium)?(?: la| rang)?|ghi nho)[, ]+)*";

    public static final Pattern PUT = Pattern.compile("^" + LEAD + "(?:cat|bo|de|giau|nhet|dat|treo) (.+?) (?:o|trong|vao|vo|tai|duoi|tren) (.+)$");
    public static final Pattern IS_AT = Pattern.compile("^" + LEAD + "(.+?) (?:(?:dang |thi |gio |hien )*(?:de|cat|nam|treo|bo) (?:o|trong|tai|vao)|(?:dang |thi |gio |hien )*(?:de|o)) (?!dau\\b|cho nao\\b)(.+)$");
    public static final Pattern SPOT_FIRST = Pattern.compile("^" + SPOT + ".*");
    public static final Pattern NOT_AN_ITEM = Pattern.compile("(?:de |cat )?(?:mai|mot|hom|lat|chut|danh|toi|minh|no|anh|chi|em|ban|ai|gio|cai do|quan|hang|cong ty|truong|benh vien|khong|chua|thay|cung|a|nha|cho)\\b.*|.*\\b(?:tien|luong|gio|phut|mat khau|pass|dia chi|song|lam viec|ban do|khong)\\b.*");
    /** “Đâu có két sắt, …”: nói chỗ cũ sai, không phải tên món. */
    public static final Pattern DENIED = Pattern.compile("(?iu).*(?<!\\p{L})(?:không phải|đâu có|đâu phải|chẳng phải|không còn)(?!\\p{L}).*");
    public static final Pattern SPOT_END = Pattern.compile("(?iu)\\s+(?:rồi|nhé|nha|cơ|mới đúng)$");
    public static final Pattern NOT_KEEPING = Pattern.compile(".*\\btieu de\\b.*|^.*\\b(?:dang xem|dang ngoi|dang ngu|dang lam)\\b.*|^(?:(?:tat|bat|mo) (?:(?:cac |het |may )?(?:bong )?den|quat|tivi|tv|dieu hoa|may lanh)|van tat)\\b.*|^(?:lam the nao|lam sao|tai sao|vi sao)\\b.*|^(?:ghi|luu|note)(?: chu)? ?:.*|^(?:mua|ban|chi|nhac|dat lich|hen|hoc|tim|xoa|huy)\\b.*|.*\\b(?:nhac (?:minh|toi)|de (?:mai|danh|lat|sau)|cat canh)\\b.*|.*\\d{1,3} ?(?:k|tr|trieu|nghin|ngan)\\b.*");

    // ---- hỏi
    public static final Pattern WHERE = Pattern.compile("^(?:(?:tim|nho)(?: giup| ho)?(?: minh)? )?(?:cai |cuc |chiec )?(.+?)(?: cua (?:minh|toi))? (?:(?:dang |de |cat |nam |o )*(?:dau|cho nao))(?: (?:roi|mat|mat tieu|mat roi|ta|nhi|vay|the|a))*$");
    public static final Pattern CONTENTS = Pattern.compile("^(?:trong|o|tren|duoi) (.+?) (?:co|de|cat|dang co) (?:nhung )?(?:gi|do gi|cai gi)$|^(?:hom bua |hom truoc )?(?:minh |toi )?(?:de|cat|bo) (?:do gi|cai gi|nhung gi|gi) (?:o|trong|vao) (.+?)(?: vay| the)?$");
    public static final Pattern LIST = Pattern.compile("^(?:liet ke|xem|cho xem)(?: het| tat ca)?(?: cac)? do (?:da |dang )?(?:cat|de)$|^(?:da |dang )?cat nhung (?:do )?gi$");
    public static final Pattern LATEST = Pattern.compile("^tim (?:giup |ho )?(?:cai|do|mon) (?:minh |toi )?(?:moi|vua) (?:cat|de)$");
    public static final Pattern OTHER = Pattern.compile("^(?:the )?con (?:cai|mon) kia(?: thi sao| dau)?$");

    // ---- chỉnh món đang nói tới
    public static final Pattern MOVE = Pattern.compile("^(?:gio )?(?:(?:da )?(?:chuyen|doi|de|cat|mang)(?: no)? )(?:sang|qua|vao|ve|len|xuong|o) (.+?)(?: roi)?$|^(?:a )?nham[, ]+(?:o )?(.+?) moi dung$|^(?:a )?thay roi[, ]*(?:no )?o (.+)$");
    public static final Pattern SAME_PLACE = Pattern.compile("^(.+?) cung (?:de|cat|o)(?: o)? (?:do|day|cho do|cung cho)$");
    public static final Pattern STILL_THERE = Pattern.compile("^(?:a )?(?:dau co[, ]*)?van (?:o )?(?:cho cu|cho do|day)$");
    public static final Pattern LENT = Pattern.compile("^(?:minh |da |dang )*(?:cho (.+?) muon|(.+?) muon)(?: mat)? roi$");
    public static final Pattern RETURNED = Pattern.compile("^(?:no|ho|\\S+) (?:da )?tra(?: lai)?(?: minh)?(?: roi)$");
    public static final Pattern DETAIL = Pattern.compile("^(?:no )?(?:nam|o)(?: o)? (ben (?:trai|phai|trong|ngoai|duoi|tren)|phia .+|tang .+|goc .+|sat .+|duoi cung|tren cung)(?: ay| do)?$");
    public static final Pattern BEFORE = Pattern.compile("^(?:truoc (?:day|do|kia)|hoi truoc|luc truoc) (?:no )?(?:de|cat|o)(?: o)? dau$");
    public static final Pattern REMOVE = Pattern.compile("^(?:xoa|quen)(?: no| cai nay| mon nay)?(?: di)?$");
    public static final Pattern LOCK = Pattern.compile("^khoa (?:thong tin|cai|ghi chu|muc) nay(?: lai)?$");
    public static final Pattern LOST = Pattern.compile("^(?:bi )?mat (?:roi|tieu|mat roi)$");
    public static final Pattern NOT_FOUND = Pattern.compile("^(?:khong|chang|dau) (?:thay|co)(?: o do| o day| dau)?(?: ca)?$|^tim (?:khong|chang) thay$");

    /** Từ đệm trong tên món, bỏ ra trước khi so. */
    public static final Pattern FILLER = Pattern.compile("\\b(?:cai|cuc|chiec|quyen|cuon|day|the|tam|bo|cua|minh|toi|con|em|nha|do|giay|to)\\b");

    private KeepingPatterns() {
    }
}
