package vn.botnhacviec.aihelp.constants;

import vn.botnhacviec.feature.constants.MoneyWordPatterns;

import java.util.regex.Pattern;

/** Câu kể vòng vo nhưng rõ ý. Bot chỉ đoán rồi hỏi lại, nên mẫu ở đây rộng hơn mẫu câu lệnh. */
public final class HardPhrasePatterns {

    private static final String AMOUNT = MoneyWordPatterns.AMOUNT;
    private static final String NAME = "([a-z]\\S*(?: [a-z]+){0,2}?)";

    /** Chuyện giả định, chuyện xưa, chuyện người khác: không đoán. */
    public static final Pattern NOT_REAL = Pattern.compile(".*\\b(?:gia ma|uoc gi|neu|hoi do|ngay xua|hoi xua|dinh|tinh mua|doanh thu|phim|bao cho|nghe noi|noi choi|ma thoi|co khi|hinh nhu|tuong|mo thay)\\b.*");

    // ---- tiêu tiền
    /** Phải có lời kể đứng trước; “mất toi 24k” thì phần thu chi tự hiểu được. */
    public static final Pattern GONE = Pattern.compile("^.+ (?:bay mat|bay mau|di mat|di tong|mat toi|ngon het|ngon|dot het|dot|chay mat|ton mat|di dut|da di) " + AMOUNT + "(?: (?:tien |cho )?(.+))?$");
    public static final Pattern EATEN_BY = Pattern.compile("^(?:tinh ra |tong ra |hoa ra )?(?:rieng )?(.+?) (?:ngon|an|dot|ton|cuon)(?: het| mat| cua minh)+ " + AMOUNT + "$");
    public static final Pattern FORGOT_TO_LOG = Pattern.compile("^(hom qua|hom kia|hom nay|sang nay|hoi sang)?[, ]*(?:minh )?quen (?:chua )?ghi[, ]+(.+?) (?:chac |khoang |co |tam |cung |gan )+" + AMOUNT + "$");
    public static final Pattern EACH_PAID = Pattern.compile("^(.+?) (?:voi|va) (?:minh|toi) moi (?:dua|nguoi) (?:bo ra |gop |chi )+" + AMOUNT + " (.+)$");

    // ---- nợ
    public static final Pattern PAID_FOR = Pattern.compile("^(?:ma )?(.+?) (?:quen vi|quen mang tien|het tien|khong mang tien)(?: nen)? (?:minh|toi) (?:phai )?(?:tra|dong)(?: gium| giup| ho| thay)* " + AMOUNT + "$");
    public static final Pattern PAID_HALF = Pattern.compile("^(?:bua truoc |hom truoc |hom bua |lan truoc )?" + NAME + " (?:co )?cho (?:minh |toi )?(?:muon|vay) " + AMOUNT + "[, ]+(?:nay |gio )?(?:moi )?tra (?:duoc )?(?:mot )?nua(?: thoi| roi)?$");
    public static final Pattern WILL_PAY = Pattern.compile("^" + NAME + " (?:hen|hua|bao) (.+?) (?:se )?tra(?: lai)?(?: minh| toi)? " + AMOUNT + "(?:[, ]+.*)?$");

    // ---- nhắc, hỏi
    public static final Pattern AFRAID_TO_FORGET = Pattern.compile("^(?:tam |khoang |co )?(.+?) (?:the nao |kieu gi |bang moi gia )?(?:minh )?(?:cung )?phai (.+?)[, ]+(?:minh )?(?:so|lo|hay|de) quen(?: ghe| qua| lam| mat)*$");
    public static final Pattern ANYTHING_ON = Pattern.compile("^khong (?:biet|nho) (.+?) (?:minh )?(?:co )?(?:ket|vuong|ban|dinh)(?: lich)? (?:gi|viec gi)(?: khong)?(?: nhi| ta)?$");
    public static final Pattern MONEY_VANISHES = Pattern.compile("^(?:dao nay|do nay|thang nay)? ?tien (?:cu |no )?(?:di dau|bay dau|chay dau)(?: het| mat| sach)*(?: roi| vay| the| nhi| ta)*$");

    // ---- trả lời câu bot vừa đoán
    public static final Pattern AGREE = Pattern.compile("^(?:u|uh|uhm|o|ok|oke|okie|co|dung|dung roi|dong y|duoc|vang|da|chuan|phai)(?:[, ]+(?:ghi|dat|lam|luu)(?: di| giup| ho| luon| gium)*| roi| di| do)*$|^(?:ghi|dat|lam|luu)(?: di| giup| ho| luon| gium)*$");
    public static final Pattern REFUSE = Pattern.compile("^(?:khong|thoi|ko)(?:[, ]+(?:can|phai|dau|ghi|dat|nua|ma|noi choi|noi dua|dua|thoi|dung ghi|khoi))*$|^(?:noi|dua) choi(?: thoi| ma)*$");

    // ---- bật tắt
    public static final Pattern ON = Pattern.compile("^(?:bat|mo) (?:lai )?(?:ai|tri tue nhan tao)(?: di| len| cho minh)*$|^cho bot dung ai(?: voi| cho)? ?(?:cau kho)?$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|ngung|bo) (?:ai|dung ai)(?: di)?$|^dung dung ai(?: nua)?$");
    public static final Pattern ON_SHORT = Pattern.compile("^bat lai(?: di)?$");
    public static final Pattern LIMIT = Pattern.compile("^(?:moi ngay )?(?:toi da|khong qua) (\\d{1,3}) (?:cau|luot|lan)(?: (?:mot|moi) ngay)?$");
    public static final Pattern NOT_MONEY = Pattern.compile("^dung dung (?:ai )?(?:cho|voi) (?:chuyen |viec )?tien(?: bac| nong)?$");
    public static final Pattern STATUS = Pattern.compile("^(?:hom nay )?(?:da )?dung (?:het )?(?:may|bao nhieu) (?:luot|cau|lan)(?: roi)?$|^(?:ai )?(?:dang )?bat khong$|^ai dang bat (?:khong|hay tat)$");
    public static final Pattern HISTORY = Pattern.compile("^(?:cau nao|nhung cau nao|cau gi) (?:da )?gui di(?: roi)?$|^xem (?:nhung )?cau da gui$");
    public static final Pattern CLEAR = Pattern.compile("^xoa (?:het )?(?:nhung |cac )?cau da gui(?: di)?$");
    public static final Pattern AUTO = Pattern.compile("^(?:cho )?tu ghi luon(?:[, ]*(?:khoi|dung|khong can) hoi)?$");
    public static final Pattern PRIVACY = Pattern.compile("^co gui (?:tin|cau|chu)(?: nhan)?(?: cua (?:minh|toi))? ra ngoai (?:khong|ko)$");
    public static final Pattern MASKING = Pattern.compile("^(?:co )?(?:che|giau) (?:ten|so).* chua$");
    public static final Pattern PRICE = Pattern.compile("^(?:co )?(?:ton|mat) (?:tien|phi)(?: gi)? (?:khong|ko)$");
    public static final Pattern WHY = Pattern.compile("^(?:sao|tai sao) bot (?:lai )?khong hieu(?: cau| minh)*.*$");
    public static final Pattern FORGET = Pattern.compile("^quen (?:het )?(?:may |nhung )?(?:loi|cau|chuyen) (?:minh |toi )?(?:vua|moi) noi(?: di)?$");
    public static final Pattern SECRET = Pattern.compile(".*\\b(?:mat khau|pass|password|ma pin|otp)(?: cua (?:minh|toi))? (?:la|:) ?\\S+.*");

    // ---- che chữ trước khi gửi ra ngoài
    public static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    public static final Pattern LINK = Pattern.compile("https?://\\S+");
    /** Số điện thoại, số tài khoản, số giấy tờ. Số tiền viết 500.000 thì giữ. */
    public static final Pattern LONG_NUMBER = Pattern.compile("(?<![\\d.])(?!\\d{1,3}(?:\\.\\d{3})+(?![\\d.]))\\+?\\d(?:[ .-]?\\d){7,}(?!\\d)");
    public static final Pattern CAPITAL_NAME = Pattern.compile("(?<![\\p{L}\\d])\\p{Lu}\\p{Ll}+(?: \\p{Lu}\\p{Ll}+)*");
    public static final Pattern PLACEHOLDER = Pattern.compile("\\[(?:TEN|SO|LINK|MAIL)\\d+]");

    // ---- câu lệnh AI được phép trả về, viết trên câu đã bỏ dấu và đã thay chỗ che
    public static final Pattern ALLOWED = Pattern.compile("^(?:(?:chi|thu) .+ \\d.*|nhac (?:minh|toi) .+|cho .+ vay \\d.*|.+ no (?:minh|toi) \\d.*|(?:minh|toi) no .+ \\d.*|.+ tra (?:minh|toi) \\d.*|lich (?:hom nay|mai|ngay .+)|(?:thang nay|hom nay|tuan nay) chi bao nhieu|ghi: .+)$");
    public static final Pattern MONEY_COMMAND = Pattern.compile("^(?:chi|thu|cho) .*|.* no .*|.* tra .*");

    /** Một tên đã biết, đứng riêng thành chữ, không phân biệt hoa thường. */
    public static Pattern named(String name) {
        return Pattern.compile("(?iu)(?<![\\p{L}\\d])" + Pattern.quote(name) + "(?![\\p{L}\\d])");
    }

    private HardPhrasePatterns() {
    }
}
