package vn.botnhacviec.transferqr.constants;

import java.util.regex.Pattern;

/** Mẫu câu về mã QR nhận tiền, viết trên câu đã bỏ dấu. */
public final class TransferQrPatterns {

    private static final String QR = "(?:ma qr|qr|ma nhan(?: tien)?|ma chuyen khoan|ma)";
    private static final String MONEY = "\\d[\\d.,]* ?(?:k|tr\\d*|trieu(?: ruoi| \\d+)?|nghin|ngan|cu|d|dong|m)?\\d*";

    public static final Pattern SETUP = Pattern.compile("^luu (?:so )?(?:tai khoan|stk)(?: ngan hang)?(?: cua (?:minh|toi))?(?: de .*)?$|^(?:minh |toi )?(?:muon )?tao ma qr(?: nhan tien| de nhan tien)?$|^(?:cai|them|dat) (?:so )?tai khoan (?:nhan tien|ngan hang)(?: cua (?:minh|toi))?$");
    public static final Pattern ACCOUNT = Pattern.compile("(?<![\\d.,x*])(\\d{6,19})(?![\\d.,]|k\\b|tr\\b)");
    public static final Pattern HOLDER = Pattern.compile("\\b(?:ten|chu tai khoan)(?: la)? (.+)$");
    public static final Pattern WRONG = Pattern.compile("^(?:a )?(?:nham|sai|khong phai|doi|sua)\\b.*");
    public static final Pattern PROFILE_ONLY = Pattern.compile("^[a-z ]{2,20}$");
    public static final Pattern SWITCH = Pattern.compile("^(?:doi|chuyen) (?:sang|qua|thanh)(?: tai khoan)? .*\\d{6,19}.*$");
    public static final Pattern SHOW_PROFILE = Pattern.compile("^(?:dang |minh )?(?:luu|dung) (?:tai khoan|stk) nao$|^(?:xem )?tai khoan (?:da luu|nhan tien)$");
    public static final Pattern REMOVE_PROFILE = Pattern.compile("^(?:xoa|bo) (?:so tai khoan|stk|tai khoan (?:ngan hang|nhan tien|da luu))(?: da luu| cua (?:minh|toi))*$");
    /** Tin ngân hàng hoặc tin lừa “chuyển nhầm” dán vào: không phải tài khoản của mình. */
    public static final Pattern PASTED_NOTICE = Pattern.compile(".*\\b(?:chuyen nham|hoan lai|so du|sd|ps|gd)\\b.*|.{80,}");
    public static final Pattern SECRET = Pattern.compile(".*\\b(?:mat khau|password|otp|ma pin|pin)\\b.*");
    public static final Pattern ASK_PRIVACY = Pattern.compile("^(?:co |the |vay |lam vay )*an toan (?:khong|ko)(?: do| vay)?$");
    public static final Pattern ASK_TRANSFER = Pattern.compile("^(?:bot )?(?:co )?(?:tu )?chuyen (?:tien|khoan)(?: ho| giup)? duoc khong$");
    public static final Pattern ASK_MULTIPLE = Pattern.compile("^(?:luu )?(?:hai|2|nhieu|may) tai khoan (?:duoc|co duoc) khong$");

    /** Tạo mã: “tạo mã QR 50k tiền ăn”, “QR 50k”, “làm mã nhận 200k tiền phòng”. */
    public static final Pattern CREATE = Pattern.compile("^(?:cho (?:minh|toi)(?: xin)? |tao |lam |gui |xin |lay )*" + QR + " (?:nhan |chuyen khoan )?(" + MONEY + ")(?: (?!duoc|khong)(.+))?$");
    public static final Pattern CREATE_FOR = Pattern.compile("^(?:cho (?:minh|toi) |tao |lam )*" + QR + " (?:de |cho )(.+?) (?:chuyen|tra|gui)(?: cho)? (?:minh|toi) (" + MONEY + ")(?: (.+))?$");
    public static final Pattern CLAIM = Pattern.compile("^(?:tao |lam |cho minh )*" + QR + " doi (?:no |tien )?(.+?)(?: (truoc )?(?:mot )?nua)?$");
    public static final Pattern FOR_PAYER = Pattern.compile("^(?:tao |lam )+" + QR + " cho (.+?) tra(?: no| minh| tien)?$");
    public static final Pattern HALF = Pattern.compile("^(?:tao |lam )?" + QR + " (?:cho|doi) (.+?) (?:truoc )?(?:mot )?nua$");
    public static final Pattern FOR_ALL = Pattern.compile("^(?:tao |lam )?" + QR + " cho (?:tat ca|moi|het)(?: moi)?(?: nguoi)?(?: (?:dang )?no(?: minh)?)?$");
    public static final Pattern OLD_CODE = Pattern.compile("^(?:lay|gui|xem)(?: lai)? " + QR + " (?:cu )?(?:cua |cho )(.+)$");
    public static final Pattern PRONOUN = Pattern.compile("(?:no|ban ay|anh ay|chi ay|nguoi do)");
    public static final Pattern NOT_A_CODE = Pattern.compile("^(?:quet|chuyen|mua|chi)\\b.*|.*\\b(?:ma giam gia|ma so|ma cua|ma voucher)\\b.*");

    // chỉnh mã vừa tạo
    public static final Pattern NOTE = Pattern.compile("^(?:ghi |them |doi |sua )?(?:noi dung|loi nhan)(?: la| thanh| ghi)? (.+)$");
    public static final Pattern ADD_NAME = Pattern.compile("^them (?:ten )?(.+?) vao noi dung$");
    public static final Pattern LESS = Pattern.compile("^(?:bot|giam|tru)(?: di| ra)? \\d.*$");
    public static final Pattern NEW_AMOUNT = Pattern.compile("^(?:a |nham |khong phai |doi (?:thanh|sang) |sua thanh )*" + MONEY + "(?: moi dung| thoi| co| chu)*$");
    public static final Pattern NO_AMOUNT = Pattern.compile("^(?:khong can|khoi|bo)(?: ghi)? so tien\\b.*|^de (?:ho|nguoi ta|khach) tu (?:nhap|ghi)(?: so tien)?$");
    public static final Pattern SPLIT = Pattern.compile("^chia(?: deu)?(?: cho)? (\\d{1,2}|hai|ba|bon|nam) (?:nguoi|dua|ban)$");
    public static final Pattern SHOW_AGAIN = Pattern.compile("^(?:gui|xem|cho xem|dua)(?: minh| toi)? lai(?: cai)? " + QR + "$|^gui lai(?: di)?$");
    public static final Pattern USE_BANK = Pattern.compile("^(?:dung|lay|qua|chuyen qua) (?:tai khoan|stk)? ?(.+)$");
    public static final Pattern ARRIVED_QUESTION = Pattern.compile("^(?:no|ho|khach|ban ay|nguoi ta)? ?(?:da )?(?:chuyen|tra|gui)(?: tien| khoan)? chua$|^(?:tien )?(?:ve|toi|nhan duoc) chua$");
    public static final Pattern ARRIVED = Pattern.compile("^(?:minh |da )?nhan (?:duoc )?(?:tien )?roi$|^(?:tien )?(?:ve|toi) roi$");
    public static final Pattern RECORD = Pattern.compile("^(?:u |uh |ok |co )?(?:ghi(?: vao)?(?: so)?(?: thu)?|ghi thu)(?: di| luon| lai)*$");
    public static final Pattern PAID = Pattern.compile("^(?:no|ban ay|ho|\\S+) (?:da )?(?:tra|chuyen)(?: minh)?(?: roi| du roi)$");
    public static final Pattern PAID_PART = Pattern.compile("^(?:no|ban ay|ho|\\S+) (?:da |moi |chi )*(?:tra|chuyen)(?: minh)?(?: co)? (" + MONEY + ")(?: thoi| roi)?$");
    public static final Pattern POLITE = Pattern.compile("^(?:ghi |noi |nhan )?(?:kheo|lich su|nhe nhang|te nhi)(?: kheo)?(?: thoi| ti| chut)?$");
    public static final Pattern HOW_TO_PRINT = Pattern.compile("^in (?:ra )?duoc khong$");
    public static final Pattern SCAN_ERROR = Pattern.compile("^(?:quet|scan) (?:ma )?(?:khong|ko) (?:duoc|ra|an)$");
    public static final Pattern FORGET = Pattern.compile("^(?:thoi khoi|thoi khong can|khoi tao(?: nua)?|bo di|khoi)$");
    public static final Pattern CANCEL_PROFILE = Pattern.compile("^(?:thoi|khoi|khong)(?: khong)?(?: luu)?(?: nua)?(?: dau)?$");

    private TransferQrPatterns() {
    }
}
