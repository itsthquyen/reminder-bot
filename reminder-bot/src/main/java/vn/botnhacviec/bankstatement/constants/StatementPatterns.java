package vn.botnhacviec.bankstatement.constants;

import java.util.regex.Pattern;

/** Mẫu câu nhập sao kê, viết trên câu đã bỏ dấu. */
public final class StatementPatterns {

    public static final Pattern START = Pattern.compile("^(?:nhap|doc|import) (?:file )?sao ke\\b.*|^(?:minh |toi )?(?:muon )?(?:dua|gui|nhap) (?:file )?sao ke\\b.*|^(?:minh )?co file sao ke\\b.*|^nhap giao dich tu file\\b.*|^gui them thang (?:truoc|nay).*");
    public static final Pattern RESUME = Pattern.compile("^(?:duyet|xem) (?:lai |tiep )?(?:ban nhap )?sao ke$");
    public static final Pattern SPREADSHEET = Pattern.compile("(?i).+\\.(?:xlsx|csv)$");
    public static final Pattern OLD_SPREADSHEET = Pattern.compile("(?i).+\\.xls$");
    public static final Pattern PDF = Pattern.compile("(?i).+\\.pdf$");

    // ---- duyệt
    public static final Pattern COMMIT = Pattern.compile("^(?:dung roi[, ]*)?(?:ghi|luu|nhap)(?: di| het| luon| tat ca| vao)*$|^(?:dong y|ok|oke|dung roi|duoc|chuan)$");
    public static final Pattern COMMIT_SURE = Pattern.compile("^ghi (?:nhung |may )?dong (?:chac chan|da ro|ro nhom)(?: truoc)?$");
    public static final Pattern CANCEL = Pattern.compile("^(?:thoi[, ]*)?(?:huy|bo|khong ghi)(?: di| het| nua)?$|^thoi$");
    public static final Pattern KEEP = Pattern.compile("^(?:de )?(?:toi|mai|lat|luc khac)(?: nua)?(?: minh)? (?:duyet|xem|lam)(?: tiep| sau)?$");
    public static final Pattern EXCLUDE_OWN = Pattern.compile("^bo (?:may |nhung |cac )?(?:dong )?(?:chuyen (?:khoan )?noi bo|noi bo|rut tien)(?: di)?$");
    public static final Pattern EXCLUDE_ROWS = Pattern.compile("^(?:bo|xoa) (?:cac )?dong ((?:\\d{1,4})(?:(?: ?,| va| voi| dong)+ ?\\d{1,4})*)(?: di)?$");
    public static final Pattern ONLY_OUT = Pattern.compile("^(?:chi )?(?:lay|ghi) (?:moi )?(?:tien ra|khoan chi)(?: thoi)?$");
    public static final Pattern ONLY_IN = Pattern.compile("^(?:chi )?(?:lay|ghi) (?:moi )?(?:tien vao|khoan thu)(?: thoi)?$");
    public static final Pattern MINIMUM = Pattern.compile("^bo (?:nhung |cac |may )?khoan (?:duoi|nho hon) (.+)$");
    public static final Pattern FROM_DAY = Pattern.compile("^(?:lay )?tu (.+?) tro di(?: thoi)?$");
    public static final Pattern ROW_CATEGORY = Pattern.compile("^dong (\\d{1,4}) (?:la|thanh|->) (.+)$");
    public static final Pattern RULE = Pattern.compile("^(?:(tu gio|tu nay|lan sau) )?(?:tat ca |sua |doi |con )?(.+?)(?: luon)? (?:cho vao|la|thanh|vao) (?:nhom )?(.+)$");
    public static final Pattern CORRECT_CATEGORY = Pattern.compile("^(?:a )?(?:khong[, ]+|nham[, ]+)(?:la )?(.+)$");
    public static final Pattern MARK_MANUAL = Pattern.compile("^khoan (.+?) (\\d\\S*(?: ?(?:k|tr|trieu|nghin|ngan|cu|dong|d)\\S*)?) (?:minh |toi )?(?:da )?ghi (?:tay )?roi$");
    public static final Pattern DEBT = Pattern.compile("^(?:cai |khoan |dong )?(?:ck|chuyen khoan|chuyen tien)(?: cho| cua)? (.+?) la (?:tra no|tien no|no)$");
    public static final Pattern REFUND = Pattern.compile("^(?:may )?khoan hoan tien (?:thi )?tru(?: di| ra)?$");
    public static final Pattern OWNER = Pattern.compile("^khoan (.+?) (?:vua nhap |do )?(?:la )?cua (.+)$");
    public static final Pattern TRANSFER_WORDS = Pattern.compile("^(?:chuyen khoan|chuyen noi bo|noi bo|rut tien)$");
    public static final Pattern BILL_WORDS = Pattern.compile("^(?:hoa don|tien nha|nha cua)$");

    // ---- hỏi
    public static final Pattern HOW_MANY_DUPLICATES = Pattern.compile("^(?:co )?(?:bao nhieu|may) dong (?:bi )?trung$");
    public static final Pattern HOW_MUCH_OUT = Pattern.compile("^tong (?:tien )?(?:ra|chi) (?:la )?bao nhieu$");
    public static final Pattern UNKNOWN = Pattern.compile("^(?:may |nhung )?dong (?:nao )?(?:chua (?:biet|ro) nhom)(?: la gi| dau)?$");
    public static final Pattern HOW_MANY = Pattern.compile("^(?:da )?ghi (?:duoc )?(?:bao nhieu|may) khoan(?: roi)?$");
    public static final Pattern LAST = Pattern.compile("^lan truoc nhap (?:toi|den) (?:ngay nao|dau)$");
    public static final Pattern UNDO = Pattern.compile("^(?:hoan tac|bo|huy)(?: (?:lan )?nhap(?: vua roi| do)?)$|^hoan tac$");
    public static final Pattern DELETE_FILE = Pattern.compile("^xoa (?:file|tep)(?: goc)?(?: di)?$");
    public static final Pattern COLUMNS = Pattern.compile("^cot (?:ngay ([a-z]{1,2})[, ]+)?(?:noi dung ([a-z]{1,2})[, ]+)?(?:tien ra ([a-z]{1,2})[, ]+(?:va )?tien vao ([a-z]{1,2})|so tien ([a-z]{1,2}))$");

    // ---- hướng dẫn
    public static final Pattern WHAT = Pattern.compile("^sao ke la (?:gi|cai gi)(?: vay)?$");
    public static final Pattern WHERE = Pattern.compile("^(?:lay|tai|xuat) (?:file|sao ke)(?: sao ke)?(?: nay)? (?:o dau|the nao|sao|kieu gi)$");
    public static final Pattern PASSWORD = Pattern.compile("^(?:file|tep)(?: nay)? (?:co|bi|doi) (?:mat khau|pass)(?: thi sao)?$");
    public static final Pattern PRIVACY = Pattern.compile("^co (?:bi )?lo thong tin (?:gi )?(?:khong|ko)$|^co an toan (?:khong|ko)$");
    public static final Pattern WHICH_COLUMN = Pattern.compile("^cot nao (?:la )?tien (?:ra|vao)(?: vay)?$");
    public static final Pattern ON_WEB = Pattern.compile("^(?:xem |duyet )?tren web duoc (?:khong|ko)$");

    private StatementPatterns() {
    }
}
