package vn.botnhacviec.bankfeed.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Mẫu câu duyệt giao dịch ngân hàng, viết trên câu đã bỏ dấu. */
public final class BankFeedPatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;

    // ---- nối, ngắt
    public static final Pattern CONNECT = Pattern.compile("^(?:noi|ket noi|lien ket|them) (?:voi )?(?:ngan hang|tai khoan)(?: ngan hang)? .+$|^tu (?:dong )?ghi giao dich .+$|^(?:minh )?muon bot tu biet khi tai khoan .+$");
    /** “nối ngân hàng”, chưa nói ngân hàng nào. */
    public static final Pattern CONNECT_ANY = Pattern.compile("^(?:noi|ket noi|lien ket|them) (?:voi )?(?:tai khoan )?ngan hang(?: (?:bang|qua) dien thoai)?(?: (?:giup|gium|di|nhe|nha|minh))*$");
    public static final Pattern CONNECT_PHONE = Pattern.compile("^(?:noi|ket noi|lien ket) (?:voi )?dien thoai(?: (?:voi )?(?:bot|ngan hang))?(?: (?:giup|gium|di|nhe|nha|minh))*$");
    public static final Pattern NEW_ADDRESS = Pattern.compile("^(?:doi|tao|cap|xin) (?:lai )?dia chi (?:moi )?(?:cua )?(?:dien thoai|ngan hang|nhan tin)(?: moi| khac)?$");
    public static final Pattern AUTO_ON = Pattern.compile("^(?:bat|mo) (?:che do )?tu (?:dong )?ghi(?: (?:giao dich|chi tieu|ngan hang|tin ngan hang|luon|di|nhe))*$"
            + "|^tu (?:dong )?ghi (?:giao dich|chi tieu)(?: ngan hang)?(?: (?:luon|di|nhe|giup minh))*$");
    public static final Pattern AUTO_OFF = Pattern.compile("^(?:tat|bo|ngung|dung|thoi) (?:che do )?tu (?:dong )?ghi(?: (?:giao dich|chi tieu|ngan hang|tin ngan hang|di|nhe|nua))*$");
    /** Vì sao tiền chỉ chuyển chỗ, để nói lại trong bảng buổi tối. */
    public static final Pattern CASH = Pattern.compile("\\b(?:rut tien|atm|cash withdrawal)\\b");
    public static final Pattern SAVING = Pattern.compile("\\b(?:tiet kiem|tat toan)\\b");
    public static final Pattern TOP_UP = Pattern.compile("\\bnap (?:tien )?(?:vi|momo|zalopay)\\b");
    public static final Pattern MORE = Pattern.compile("^(?:them|noi them) (.+?)(?: nua)?$");
    public static final Pattern DISCONNECT = Pattern.compile("^(?:ngat|huy|tat|bo) (?:ket noi|noi|lien ket)(?: ngan hang)?$");
    public static final Pattern CANCEL = Pattern.compile("^(?:thoi[, ]*)?(?:de )?(?:minh |toi )?(?:tu )?nhap tay(?: cung duoc| thoi)?$");
    public static final Pattern STATUS = Pattern.compile("^(?:dang )?noi (?:nhung )?(?:ngan hang )nao$|^dang noi (?:nhung )?ngan hang nao$|^lau (?:roi |qua )?khong thay bao(?: gi)?$");
    public static final Pattern ONLY_OUT = Pattern.compile("^chi (?:theo doi|bao|lay) tien ra(?: thoi)?$");
    public static final Pattern ONLY_IN = Pattern.compile("^chi (?:theo doi|bao|lay) tien vao(?: thoi)?$");
    public static final Pattern MINIMUM = Pattern.compile("^khoan duoi " + AMOUNT + " (?:thi )?(?:khoi|dung|khong can) bao$");
    public static final Pattern QUIET = Pattern.compile("^(?:ban )?dem (?:thi )?(?:gom lai|dung bao)[, ]*(?:sang (?:moi )?bao)?$");
    public static final Pattern AUTO = Pattern.compile("^cho tu ghi(?: luon)?(?: khoi hoi| dung hoi)?$|^tu ghi luon(?: khoi hoi)?$");

    // ---- hỏi
    public static final Pattern SAFE = Pattern.compile("^(?:co )?an toan (?:khong|ko)$|^co (?:bi )?lo (?:gi|thong tin)(?: gi)? (?:khong|ko)$");
    public static final Pattern NEEDS_PASSWORD = Pattern.compile("^(?:co )?can (?:mat khau|pass|otp)(?: gi)? (?:khong|ko)$");
    public static final Pattern PASSWORD = Pattern.compile(".*\\b(?:mat khau|pass|password|otp|ma pin)(?: cua (?:minh|toi))? (?:la|:) ?\\S+.*");
    public static final Pattern PRICE = Pattern.compile("^(?:co )?(?:mat|ton) (?:phi|tien) (?:gi )?(?:khong|ko)$");
    public static final Pattern READ_ONLY = Pattern.compile("^(?:co )?(?:rut|chuyen|lay) (?:duoc )?tien(?: cua (?:minh|toi))?(?: duoc)? (?:khong|ko)$");
    public static final Pattern NOT_ME = Pattern.compile("^(?:minh|toi) (?:dau co|khong(?: he)?|co) (?:mua|chi|lam|tieu)(?: dau| gi)?$");
    public static final Pattern EXPLAIN = Pattern.compile("^(?:khoan|cai) (?:gi|nao) (?:day|vay|the)$|^(?:cua ai|tien gi)(?: vay| day)?$");
    public static final Pattern PENDING = Pattern.compile("^con (?:may|bao nhieu) khoan chua (?:duyet|ghi)$");

    // ---- duyệt
    public static final Pattern ACCEPT = Pattern.compile("^(?:ghi|luu|dong y|ok|oke|duoc|u|uh)(?: di| luon| lai| nha)*$");
    public static final Pattern ACCEPT_INTO = Pattern.compile("^(?:ghi |cho |xep )?(?:vao |la )?(?:nhom )?(.+)$");
    public static final Pattern SKIP = Pattern.compile("^(?:thoi[, ]*)?bo qua(?: di| khoan nay)?$");
    public static final Pattern SKIP_DUPLICATE = Pattern.compile("^(?:cai|khoan) (?:nay|do) (?:minh )?(?:da )?ghi roi$");
    public static final Pattern LATER = Pattern.compile("^(?:de )?(?:toi|mai|lat|sau)(?: nua)? (?:xem|tinh|duyet)(?: sau)?$");
    public static final Pattern BOUGHT_FOR = Pattern.compile("^(?:mua|tra|dong) (?:giup|gium|ho|dum) (.+)$");
    public static final Pattern DEBT_OF = Pattern.compile("^tra no (?:cho )?(.+?)(?: do| day)?$");
    public static final Pattern DEBT_BACK = Pattern.compile("^(?:no|nguoi do|ban do|co ay|anh ay) (?:tra|chuyen) (?:lai )?(?:no|tien no)(?: do| day)?$");
    public static final Pattern OWN_TRANSFER = Pattern.compile("^(?:minh |toi )?chuyen (?:qua|sang) (?:vi|tai khoan|the) (?:kia|khac)(?: cua minh)?(?: thoi)?$");
    public static final Pattern RULE = Pattern.compile("^(?:tu gio|tu nay|lan sau) (.+?) (?:cu |thi )?(?:ghi|xep|la|cho vao)(?: vao)? (.+)$");
    public static final Pattern SPLIT = Pattern.compile("^chia doi (?:voi|cho) (.+)$");
    public static final Pattern KEEP_FOR = Pattern.compile("^(.+?) gui nho giu ho$|^giu ho (.+)$");
    public static final Pattern SENT_BY_MISTAKE = Pattern.compile("^chuyen nham[, ]*(?:minh |toi )?(?:phai )?tra lai.*$");
    public static final Pattern REFUND = Pattern.compile("^(?:hoan tien|tien hoan)(?: don hang| hang)?$");
    public static final Pattern INCOME = Pattern.compile("^(?:la )?(?:tien )?(luong|thuong|gop.*|ban hang|lai|qua|hoa hong|lam them|cho thue.*)$");
    public static final Pattern CHANGE_CATEGORY = Pattern.compile("^(?:a )?(.+?) (?:moi dung|chu)$|^(?:a )?(?:nham|khong)[, ]+(.+)$");
    public static final Pattern DELETE = Pattern.compile("^(?:xoa|bo) khoan (?:do|nay|vua roi|vua ghi)$");
    public static final Pattern STILL_OWES = Pattern.compile("^(?:the )?con (?:thieu|no) bao nhieu(?: nua)?$");
    /** Tiền ra mà nội dung nói tới vay nợ thì phải hỏi, vì có thể là trả nợ chứ không phải tiêu. */
    public static final Pattern ABOUT_DEBT = Pattern.compile("\\b(?:tra no|tra tien (?:no|vay)|cho (?:vay|muon)|tra lai|hoan lai|vay|muon tien)\\b");
    /** Tiền vào chắc chắn là thu nhập: lương, thưởng, lãi tiền gửi. */
    public static final Pattern CLEAR_INCOME = Pattern.compile("\\b(?:(?:tra|chi|tt|thanh toan|nhan|tien|tam ung) luong|luong (?:t|thang|ky) ?\\d+|salary|payroll"
            + "|(?:tien |chi |tra )thuong|tra lai (?:tien gui|tk|tai khoan)|lai (?:tien gui|nhap goc))\\b");
    /** Tên người chuyển trong nội dung ngân hàng ghi. */
    public static final Pattern SENDER = Pattern.compile("(?iu)^(?:từ |tu |của |cua )?(\\p{L}+(?: \\p{L}+){0,4}?)(?: (?:chuyển|chuyen|ck|gửi|gui|tra|trả)\\b.*)?$");

    private BankFeedPatterns() {
    }
}
