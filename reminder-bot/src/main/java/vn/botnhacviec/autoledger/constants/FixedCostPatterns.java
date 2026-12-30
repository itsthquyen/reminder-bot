package vn.botnhacviec.autoledger.constants;

import java.util.regex.Pattern;

/** Cách nói về khoản trả đều hằng tháng, viết trên câu đã bỏ dấu. */
public final class FixedCostPatterns {

    public static final Pattern MONTHLY = Pattern.compile("\\b(?:vao )?(?:(?:moi|hang|tung) thang|(?:(?:dau|cuoi) )?thang nao cung(?: vao)?)\\b");
    public static final String FIRST = "dau";
    public static final String DAY_WORD = "ngay ";
    public static final Pattern BARE_DAY = Pattern.compile("(?:mung |mong )?(\\d{1,2})(?: (?:hang|moi) thang)?");
    public static final Pattern INCOME = Pattern.compile("\\b(?:(?<!tra )(?<!phat )luong|thu nhap|tro cap|cho thue|co tuc|hoc bong)\\b");
    /** “ngày 5”, “mùng 5”, “ngày mùng 5”; không phải “5/1” hay “5h”. */
    public static final Pattern DAY = Pattern.compile("\\b(?:vao )?(?:(?:ngay )?(?:mung|mong) |ngay )(\\d{1,2})(?![\\d/.:]|h\\b|g\\b)");
    public static final Pattern EDGE_OF_MONTH = Pattern.compile("\\b(?:vao )?(dau|cuoi) thang\\b");
    public static final Pattern AUTO = Pattern.compile("\\b(?:thi )?(?:bot )?(?:cu )?(?:tu (?:dong )?ghi|ghi (?:luon|san))"
            + "(?: (?:vao so|vao|luon|giup|gium|ho|cho|minh|toi|em|khoan chi|khoan|nhe|nha|di|voi))*\\b");
    /** Câu nhờ nhắc thì để phần nhắc việc lo. */
    public static final Pattern REMIND = Pattern.compile("\\b(?:nhac|hen gio|dat lich|len lich|thong bao|goi|bao (?:minh|toi|em|truoc|lai|thuc))\\b");
    /**
     * Tiền vào, nợ, mục tiêu, hạn mức, lời từ chối hoặc chuyện đã qua thì không phải khoản cố định phải trả.
     * Đọc trên câu còn dấu, vì bỏ dấu thì “xe máy” lẫn với “mấy”, “bố mẹ” lẫn với “bỏ”, “sử dụng” lẫn với “đừng”.
     */
    public static final Pattern NOT_COST = Pattern.compile("(?iuU)\\b(?:(?<!trả )(?<!phát )lương|thu nhập|nhận|được|cổ tức|cho thuê|trợ cấp|học bổng|cho vay|nợ|mượn"
            + "|mục tiêu|tiết kiệm|để dành|ngân sách|hạn mức|tối đa|không quá|giới hạn|đã|vừa|hôm qua|hôm nay|hôm kia|bao nhiêu|mấy|nếu|không|chưa|đừng|thôi|bỏ)\\b");
    /** Như trên cho người gõ không dấu: chỉ giữ những chữ không lẫn với chữ khác. */
    public static final Pattern NOT_COST_PLAIN = Pattern.compile("\\b(?:(?<!tra )(?<!phat )luong|thu nhap|co tuc|cho thue|tro cap|hoc bong|cho vay|tra no|muc tieu"
            + "|tiet kiem|de danh|ngan sach|han muc|toi da|khong qua|gioi han|hom qua|hom nay|hom kia|bao nhieu|neu|khong)\\b");
    public static final Pattern LEAD = Pattern.compile("^(?:(?:minh|toi|em|con|nha minh|nha em|bot|a|oi|thi) )*(?:(?:phai|can|cu|se|deu|co|muon|nho) )*(?:(?:tra(?! gop)|dong|nop|thanh toan|chi) )?");
    /** Chữ thừa ở cuối tên, đọc trên câu gốc còn dấu: “nha” không dấu có thể là “nhà” nên không bỏ. */
    public static final Pattern TAIL = Pattern.compile("(?iu)(?:\\s+(?:là|la|hết|het|mất|khoảng|khoang|tầm|chừng|vào|vao|thì|thi|nhé|nhe|nhá|đi|di|giúp|giup|giùm|gium|hộ"
            + "|mình|minh|tôi|toi|em|luôn|luon|ạ|với|voi|đó|này))+$");
    public static final Pattern PUNCTUATION = Pattern.compile("[,.;:!?]+");
    public static final Pattern SPACES = Pattern.compile("\\s+");
    public static final Pattern HAS_WORD = Pattern.compile(".*\\p{L}{2,}.*");

    public static final Pattern LIST = Pattern.compile("^(?:cho )?(?:xem )?(?:cac |nhung )?khoan (?:chi )?(?:co dinh|hang thang)(?: (?:hang thang|cua minh|nao|dau))?$"
            + "|^(?:moi|hang) thang (?:minh |toi )?(?:phai )?(?:tra|dong) (?:nhung )?(?:khoan nao|gi|khoan gi)$");
    /** “tự ghi tiền nhà”: hóa đơn đã có, giờ muốn tự ghi. */
    public static final Pattern TURN_ON = Pattern.compile("^(?:bat )?tu (?:dong )?ghi (?:khoan |hoa don )?(.+?)(?: (?:hang|moi) thang)?(?: (?:giup|gium|ho)(?: minh| toi)?)?$");
    public static final Pattern TURN_OFF = Pattern.compile("^(?:tat|bo|ngung|dung|thoi|khoi) (?:tu (?:dong )?ghi|khoan co dinh) (?:khoan |hoa don )?(.+)$");
    public static final Pattern WANT_AUTO = Pattern.compile("^(?:tu (?:dong )?ghi|ghi)(?: luon| di| nhe| vao so| giup| minh)*$");
    public static final Pattern WANT_REMIND = Pattern.compile("^(?:chi )?(?:can )?nhac(?: minh| toi)?(?: thoi| la duoc| di| nhe)*$");
    public static final Pattern SKIP = Pattern.compile("^(?:bo qua|thang nay|ky nay)(?: (?:thang nay|ky nay|khoi|khong|bo qua|nghi|ghi|tra|dong|di|nhe|co))*$");
    public static final Pattern FINE = Pattern.compile("^(?:ok|oke|u|uh|duoc|dung roi|cu ghi|ghi di|ghi nhu cu)(?: di| nhe| nha| roi)*$");
    /** “tháng này 3tr2”, “lần này 3tr2 thôi”. */
    public static final Pattern THIS_MONTH = Pattern.compile("\\b(?:thang nay|ky nay|lan nay)\\b");
    /** “đổi thành 3tr2”, “từ giờ 3tr2”. */
    public static final Pattern FROM_NOW = Pattern.compile("\\b(?:doi|sua|tang len|giam con|len|xuong|tu gio|tu nay|tu thang sau)\\b");
    public static final Pattern PRESSED = Pattern.compile("([ioakryxfl])(\\d{0,18})");

    private FixedCostPatterns() {
    }
}
