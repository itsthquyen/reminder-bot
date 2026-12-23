package vn.botnhacviec.teamfund.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Mẫu câu quỹ nhóm, viết trên câu đã bỏ dấu. */
public final class FundPatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;
    private static final String EACH = "(?: ?(?:/ ?|mot |moi |1 )(?:nguoi|dua|ban))?";
    private static final String NAME = "((?:@\\S+|[a-z]+)(?: [a-z]+){0,2})";
    private static final String NAMES = "((?:@\\S+|[a-z]+)(?: [a-z]+){0,2}(?:(?: ?,| va| voi|,? cung) (?:@\\S+|[a-z]+)(?: [a-z]+){0,2})*)";

    // ---- lập quỹ
    public static final Pattern CREATE = Pattern.compile("^(?:(?:lap|tao|thu|mo|gop|dong) )?(quy(?: [a-z]+){1,5}?)(?:[, ]+(?:dong|thu|gop|moi nguoi(?: dong| gop)?))? " + AMOUNT + EACH + "(?:[, ]+(?:han|truoc) (.+))?$");
    public static final Pattern CREATE_OPENING = Pattern.compile("^(quy(?: [a-z]+){1,5}?) (?:dang |hien )?(?:co|con) (?:san )?" + AMOUNT + "$");
    public static final Pattern DUE = Pattern.compile("^(?:han|han dong|han cuoi)(?: la)? (.+)$");
    public static final Pattern TREASURER = Pattern.compile("^" + NAME + " (?:se )?(?:giu|cam) (?:tien|quy|tien quy)$");
    public static final Pattern EXEMPT = Pattern.compile("^" + NAMES + " (?:duoc )?(?:mien dong|khong (?:phai |can )?dong|khoi dong)$");
    public static final Pattern NEW_AMOUNT = Pattern.compile("^(?:a )?(?:nham[, ]+)?(?:doi (?:thanh|lai) |moi nguoi )?" + AMOUNT + EACH + "(?: thoi)?$");
    public static final Pattern HALF = Pattern.compile("^" + NAME + " (?:chi )?dong (?:mot )?nua(?: thoi)?$");
    public static final Pattern MONTHLY = Pattern.compile("^(?:thu |dong )?(?:hang|moi) thang(?: thu)?$");
    public static final Pattern REMIND_BEFORE = Pattern.compile("^nhac truoc (?:han )?(\\d{1,2}) ngay$");
    public static final Pattern RENAME = Pattern.compile("^doi ten (?:quy )?(?:thanh|la) (.+)$");
    public static final Pattern EXTRA = Pattern.compile("^(?:thieu tien roi[, ]+)?thu them " + AMOUNT + EACH + "$");
    public static final Pattern QR = Pattern.compile("^gui (?:ma )?qr cho (?:moi nguoi|ca nhom)$");

    // ---- đóng tiền
    public static final Pattern PAID = Pattern.compile("^" + NAMES + " (?:da )?(?:dong|nop|gop|chuyen)(?: tien| quy)?(?: roi| du roi| xong)+$");
    public static final Pattern PAID_AMOUNT = Pattern.compile("^" + NAME + " (?:da )?(?:dua|dong|nop|gop|chuyen)(?: truoc)? " + AMOUNT + "(?: roi)?$");
    public static final Pattern ALL_PAID = Pattern.compile("^(?:moi nguoi|ca nhom|tat ca)(?: da)? dong (?:du|het|xong)(?: roi)?$|^du het roi$");
    public static final Pattern CLAIM = Pattern.compile("^(?:em|minh|toi|anh|chi|to|tui)(?: vua| da| moi)? (?:chuyen|dong|nop|gop)(?: tien| khoan| quy)?(?: roi| xong| nha| a| nhe)+$");
    public static final Pattern CLAIM_FOR = Pattern.compile("^(?:em|minh|toi|anh|chi) (?:dong|chuyen|nop) (?:(?:luon |giup )*cho (?:ca )?|(?:luon |giup )?ca |giup )" + NAME + "(?: luon| roi| nha)*$");
    public static final Pattern RECEIVED = Pattern.compile("^(?:ok[, ]*|oke[, ]*)?(?:da )?nhan(?: duoc)?(?: tien)?(?: roi)?$|^(?:ok|oke)$");
    public static final Pattern NOT_RECEIVED = Pattern.compile("^(?:chua (?:thay|nhan duoc|nhan|co)|khong thay)(?: gi| tien| dau)*$");
    public static final Pattern NOT_THEM = Pattern.compile("^(?:a )?nham[, ]+(?:la )?" + NAME + "$");
    public static final Pattern OVERPAID = Pattern.compile("^" + NAME + " dong du[, ]+tra lai " + AMOUNT + "$|^(?:tra lai|hoan(?: lai)?)(?: cho)? " + NAME + " " + AMOUNT + "$");
    public static final Pattern REFUND = Pattern.compile("^(?:hoan|tra)(?: tien| lai)?(?: cho)? ((?:@\\S+|[a-z]+)(?: [a-z]+){0,2}?)(?: di| nha| nhe)*$");
    public static final Pattern LEFT_GROUP = Pattern.compile("^" + NAME + " (?:da )?(?:roi|out|thoat|nghi) nhom(?: roi)?$");

    // ---- chi
    public static final Pattern EXPENSE = Pattern.compile("^(?:chi(?: quy)?|lay quy|rut quy|quy chi) " + AMOUNT + "(?: (?:de|cho|tien))?(?: (.+))?$");
    public static final Pattern EXPENSE_LABEL_FIRST = Pattern.compile("^(?:chi quy|lay quy) ([^\\d]+?)(?: het)? " + AMOUNT + "$");
    public static final Pattern ADVANCE = Pattern.compile("^" + NAME + " (?:da )?ung(?: truoc| ra)? " + AMOUNT + "(?: (?:de|cho|tien))?(?: (.+))?$");
    public static final Pattern DELETE_EXPENSE = Pattern.compile("^(?:xoa|bo) khoan (?:do|nay|vua roi)$");

    // ---- hỏi
    public static final Pattern UNPAID = Pattern.compile("^(?:con )?ai chua (?:dong|nop|gop|chuyen)(?: tien| quy)*$");
    public static final Pattern REMIND = Pattern.compile("^nhac (?:may |nhung )?(?:ai|nguoi|dua) chua dong(?: di)?$");
    public static final Pattern COLLECTED = Pattern.compile("^(?:thu )?duoc bao nhieu(?: tien)?(?: roi)?$");
    public static final Pattern BALANCE = Pattern.compile("^(?:quy )?(?:con|dang co) (?:lai )?bao nhieu(?: tien)?(?: trong quy)?$");
    public static final Pattern EXPENSES = Pattern.compile("^(?:quy )?(?:da )?chi (?:nhung |cho )?(?:gi|nhung gi)(?: roi)?$");
    public static final Pattern SPLIT_REST = Pattern.compile("^chia (?:lai )?(?:phan |tien )?(?:du|con lai|thua)(?: di)?$");
    public static final Pattern EXPORT = Pattern.compile("^(?:xuat|gui) bang(?: quy)?(?: cho (?:moi nguoi|ca nhom))?(?: xem)?$");
    public static final Pattern HISTORY = Pattern.compile("^(?:cho (?:em|minh|toi) )?xem lich su(?: sua| quy)*$");
    public static final Pattern CLOSE = Pattern.compile("^(?:dong|ket thuc|chot) quy(?:[, ]+xong roi| di| luon| nha)*$");
    public static final Pattern CANCEL = Pattern.compile("^(?:huy|xoa) quy(?: nay| di)*$");
    /** Câu tự nói tới quỹ, hiểu được dù nhóm vừa nói chuyện khác. */
    public static final Pattern ABOUT_FUND = Pattern.compile(".*\\bquy\\b.*");
    public static final Pattern SEPARATOR = Pattern.compile(" ?, ?(?:cung )?| (?:va|voi) ");
    /** “Minh” viết hoa không dấu là tên người, không phải “mình”. */
    public static final Pattern NAMED_MINH = Pattern.compile("Minh(?: .*)?");

    private FundPatterns() {
    }
}
