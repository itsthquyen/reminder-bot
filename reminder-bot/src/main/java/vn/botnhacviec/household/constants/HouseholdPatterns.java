package vn.botnhacviec.household.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Mẫu câu ví chung, viết trên câu đã bỏ dấu. */
public final class HouseholdPatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;
    /** Tên ví nghe là ví nhiều người; “tạo ví momo” vẫn là ví cá nhân. */
    private static final String SHARED_NAME = "((?:vi|quy) (?:gia dinh|chung|nha|ca nha|hai vo chong|vo chong|hai dua|hai me con|phong tro|du lich|nhom)(?: chung)?)";
    private static final String NAME = "([a-z@]\\S*(?: [a-z]+){0,2}?)";
    private static final String END = "(?: (?:di|luon|nha|nhe|a|roi))*";

    // ---- tạo, chọn
    public static final Pattern CREATE = Pattern.compile("^(?:minh muon )?(?:tao|lap|mo|lam) " + SHARED_NAME + "(?: (?:cho|voi|de) .+)?$");
    public static final Pattern CREATE_WITH = Pattern.compile("^(?:minh |toi )?(?:muon )?(?:dung chung|xai chung|mo chung) vi (?:voi|cung) " + NAME + "$");
    public static final Pattern WITH = Pattern.compile(".*\\b(?:voi|cho minh va|cung) ([a-z@]\\S*)$");
    public static final Pattern USING = Pattern.compile("^(?:minh |toi )?(?:(?:voi|va) " + NAME + " )?(?:dang )?(?:dung|xai) (?:chung )?" + SHARED_NAME + "(?: (?:voi|cung) " + NAME + ")?$|^" + SHARED_NAME + " cua minh (?:voi|va) " + NAME + "$");
    public static final Pattern SELECT = Pattern.compile("^(?:chon|dung|chuyen sang|doi sang|qua|ghi vao) " + SHARED_NAME + "$");
    public static final Pattern DEFAULT = Pattern.compile("^(?:tu gio |tu nay )?(?:mac dinh (?:ghi )?(?:vao )?|luon ghi (?:vao )?)" + "(?:vi chung|" + SHARED_NAME + ")$");
    public static final Pattern BACK = Pattern.compile("^(?:quay (?:lai|ve)|ve|chuyen sang|dung|chon) (?:lai )?vi (?:rieng|cua minh|ca nhan)$");
    public static final Pattern MOVE_WORD = Pattern.compile("^chuyen .*");
    public static final Pattern STATUS = Pattern.compile("^(?:minh )?dang (?:o|dung|ghi vao) vi (?:nao|gi)$");
    public static final Pattern RENAME = Pattern.compile("^doi ten (?:vi )?(?:thanh|la) (.+)$");
    public static final Pattern OPENING = Pattern.compile("^(?:ban dau|luc dau) (?:co|la) " + AMOUNT + "$");
    public static final Pattern CANCEL = Pattern.compile("^(?:thoi[, ]*)?khong (?:tao|lam|can) nua$");

    // ---- mời
    public static final Pattern INVITE = Pattern.compile("^(?:a )?(?:nham[, ]+)?moi (?:them )?" + NAME + "(?: vao(?: vi)?)?" + END + "$");
    public static final Pattern INVITE_CODE = Pattern.compile("^(?:cho (?:minh |toi )?|lay |tao )?ma moi(?: khac| moi)?" + END + "$");
    public static final Pattern RENEW = Pattern.compile("^ma (?:moi )?(?:bi )?het han(?: roi)?(?:[, ]+(?:lay|cho|tao) (?:minh )?ma (?:khac|moi))?$");
    public static final Pattern REVOKE = Pattern.compile("^huy ma(?: moi)?(?: do| nay)?" + END + "$");
    public static final Pattern JOIN = Pattern.compile("^(?:vao vi|nhap ma|ma moi|vao nha|tham gia vi) ([a-z0-9]{8})$");
    public static final Pattern JOINED = Pattern.compile("^" + NAME + " (?:da )?vao(?: vi)?(?: roi| chua)?$");
    public static final Pattern VIEW_ONLY = Pattern.compile("^(?:cho )?" + NAME + " (?:chi )?(?:duoc )?xem thoi$");
    public static final Pattern CAN_WRITE = Pattern.compile("^cho " + NAME + " (?:duoc )?ghi(?: duoc)?(?: luon)?$");

    // ---- ghi
    public static final Pattern WALLET_TAIL = Pattern.compile("^(.+?) (?:(?:vao|ghi vao|tu|bang) )?(vi chung|vi rieng|vi ca nhan|vi cua minh|" + SHARED_NAME + ")$");
    public static final Pattern EXPENSE = Pattern.compile("^(?:chi |ghi )?([a-z].*?) (?:het |mat )?" + AMOUNT + "(?: [a-z ]{2,40})?$");
    public static final Pattern AMOUNT_FIRST = Pattern.compile("^chi " + AMOUNT + " (?:cho |tien )?([a-z].+)$");
    /** Câu có tiền nhưng là việc khác, không phải khoản chi chung. */
    public static final Pattern NOT_EXPENSE = Pattern.compile(".*\\b(?:vay|muon|no|tra no|nhac|han muc|gioi han|luong|thuong|ban duoc|tien vao|thu nhap|lai|muc tieu|chuyen khoan|gia|ty gia|sua khoan|xoa khoan|bao minh|chia)\\b.*|^(?:\\+|thu |nhan |ban |sua (?:khoan|lai|thanh|so|gio|lich)|xoa |doi |huy |dat |tao |tim |neu |mo |them |bot ).*");
    public static final Pattern WROTE = Pattern.compile("^" + NAME + " (?:vua |da )?(?:ghi|tra|chi) ([a-z].*?) " + AMOUNT + "$");
    public static final Pattern PUT_IN = Pattern.compile("^" + NAME + " (?:da |vua )?(?:bo vao|gop|gop vao|nap|dua) " + AMOUNT + "(?: vao vi)?$");
    public static final Pattern TO_PERSONAL = Pattern.compile("^(?:cai nay |khoan (?:nay|do) )?(?:ghi vao|chuyen sang|cho sang|bo sang|de) vi (?:cua minh|rieng|ca nhan)$");
    public static final Pattern PAYER = Pattern.compile("^" + NAME + " (?:tra|chi|tra tien) khoan (?:do|nay)$");
    public static final Pattern EDIT = Pattern.compile("^sua (?:khoan (?:do|nay|vua roi) )?(?:thanh|lai) " + AMOUNT + "$");
    public static final Pattern DELETE_OF = Pattern.compile("^(?:xoa|bo) khoan " + NAME + " vua (?:ghi|chi)$");
    public static final Pattern DELETE = Pattern.compile("^(?:xoa|bo) khoan (?:do|nay|vua roi|vua ghi)$");

    // ---- hỏi
    public static final Pattern BALANCE = Pattern.compile("^(?:vi chung |vi |trong vi )?con (?:lai )?bao nhieu(?: tien)?(?: trong vi)?$|^" + SHARED_NAME + " con (?:lai )?bao nhieu(?: tien)?$");
    public static final Pattern PERSONAL_BALANCE = Pattern.compile("^(?:the |con )*vi (?:rieng|cua minh|ca nhan)(?: thi sao| con bao nhieu)?$");
    public static final Pattern BY_MEMBER = Pattern.compile("^(?:thang nay )?ai (?:chi|tieu|xai) nhieu (?:hon|nhat)$");
    public static final Pattern PERSON_SPENT = Pattern.compile("^" + NAME + " (?:da )?(?:chi|tieu) (?:nhung )?gi(?: vay| the)?$");
    public static final Pattern PERSON_LATEST = Pattern.compile("^" + NAME + " vua (?:ghi|chi) (?:cai )?gi(?: vay| the)?$");
    public static final Pattern CONTRIBUTIONS = Pattern.compile("^moi nguoi (?:da )?gop (?:duoc )?bao nhieu(?: roi| tien)*$");
    public static final Pattern SETTLE = Pattern.compile("^(?:neu )?chia deu (?:thi )?ai (?:phai )?(?:bu|dua|tra) (?:cho )?ai$");
    public static final Pattern LATEST = Pattern.compile("^khoan (?:nao )?(?:moi nhat|gan nhat)(?: la gi)?$");
    public static final Pattern AUTHOR = Pattern.compile("^khoan (?:do|nay) (?:la )?ai (?:ghi|chi|tra)$|^ai (?:ghi|chi) khoan (?:do|nay)$");
    public static final Pattern MY_OWN = Pattern.compile("^(?:minh |toi )?chi rieng (?:het )?bao nhieu$");
    public static final Pattern ALERT = Pattern.compile("^bao (?:minh |toi )?(?:khi|neu) .+ (?:tren|tu|qua|hon) " + AMOUNT + "$");
    public static final Pattern EXPORT = Pattern.compile("^xuat (?:excel|file|bang)(?: cua)? (?:vi chung|vi nay|" + SHARED_NAME + ")$");
    public static final Pattern PRIVACY = Pattern.compile("^(?:the )?(.+?) (?:co )?(?:thay|xem|doc) (?:duoc )?vi rieng(?: cua (?:minh|toi))?(?: duoc)? (?:khong|ko)$");
    public static final Pattern LIMIT = Pattern.compile("^(?:toi da|duoc) (?:may|bao nhieu) nguoi$");
    public static final Pattern OTHER_CHANNEL = Pattern.compile("^(?:neu )?(.+?) khong (?:dung|co|xai) (?:telegram|tele) thi (?:sao|lam sao)$");
    public static final Pattern LEAVE_HELP = Pattern.compile("^(?:neu )?roi (?:roi |vi )?thi .*(?:mat|con|sao).*$");

    // ---- rời, xóa
    public static final Pattern LEAVE = Pattern.compile("^(?:minh |toi )?(?:muon )?(?:roi|thoat|ra khoi) (?:vi|vi nay|vi chung)$");
    public static final Pattern REMOVE = Pattern.compile("^(?:cho|xoa|duoi|bo) " + NAME + " (?:ra khoi|khoi) vi(?: nay| chung)?$");
    public static final Pattern DISBAND = Pattern.compile("^(?:giai tan|xoa) (?:vi nay|vi chung|" + SHARED_NAME + ")$");
    public static final Pattern OWNER = Pattern.compile("^(?:giao|chuyen|nhuong) quyen (?:chu vi|chu|quan ly)(?: vi)? cho " + NAME + "$");
    public static final Pattern LOCK = Pattern.compile("^(?:tam )?khoa(?: vi)?(?:[, ]*khong cho ghi)?(?: nua| lai)?$");
    public static final Pattern UNLOCK = Pattern.compile("^mo (?:khoa|lai)(?: vi)?$");
    public static final Pattern SELF = Pattern.compile("^(?:minh|toi|tui|em|anh|chi|to)$");

    private HouseholdPatterns() {
    }
}
