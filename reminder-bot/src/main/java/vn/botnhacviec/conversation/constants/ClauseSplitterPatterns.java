package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ClauseSplitter dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ClauseSplitterPatterns {

    /** “…, không biết có nhớ không” là lời than kèm theo, không phải câu hỏi riêng. */
    public static final Pattern MUSING = Pattern.compile("^khong (?:biet|nho|chac|hieu)\\b.*");

    public static final String F = "(?iuU)";
    /** Tin báo của ngân hàng có nhiều dấu phẩy, chấm phẩy nhưng chỉ là một giao dịch. */
    public static final Pattern BANK_NOTICE = Pattern.compile(".*\\b(?:tk|tai khoan)\\b[ :]*[\\dx*]{3,}.*\\b(?:vnd|gd|ps|sd|so du|nd)\\b.*");
    public static final Pattern CUT = Pattern.compile(F + ",\\s+(?:(?:và|còn|rồi|với|thì) )?|[.;]\\s+|\\s+(?:và|còn|với|rồi|thì)\\s+");
    public static final Pattern REMIND = Pattern.compile(F + "(?:^|.*\\s)(?:nhắc|nhac)(?=\\s).*");
    public static final Pattern CLOCK = Pattern.compile(F + "(?<![\\p{L}\\d])\\d{1,2}(?:[hg:]\\d{0,2}| giờ| rưỡi)(?![\\p{L}\\d])");
    public static final Pattern DATE = Pattern.compile(F + "(?<![\\p{L}\\d/])(?:(?:thứ [2-7]|thứ (?:hai|ba|tư|năm|sáu|bảy)|t[2-7]|chủ nhật|cn)(?: tuần (?:sau|tới))?|ngày mai|mai|ngày kia|mốt|hôm nay|tối nay|chiều nay|(?:ngày )?\\d{1,2}/\\d{1,2}|ngày \\d{1,2})(?![\\p{L}\\d])");
    public static final Pattern SPENT = Pattern.compile("^(?:vua |moi |da )?(?:an|uong|mua|ca phe|cf|do xang|xang|grab|taxi|gui xe|dong|tra|chi|nop|di cho|com|pho|bun|thu|luong|sang an|trua an|toi an)\\b.*");
    public static final Pattern ASKS = Pattern.compile(".*(?:\\b(?:bao nhieu|gi|nao|may|dau)(?: roi| khong| the| vay)*|\\bco .+ khong|\\?)$");

    // split
    public static final Pattern HOC_DAY_BOT_BAN = 
            Pattern.compile("^(?:hoc|day bot|day ban) ?:.*|^(?:gop y|phan hoi|feedback|de xuat|bao loi|bao bug)\\b.*|.*\\b(?:hoac|neu|gia su|gia ma)\\b.*|.*\\b(?:nghia la|la hieu)\\b.*");

    // pair
    public static final Pattern NHAC_MINH_TOI_TUI = Pattern.compile(F + "\\b(?:nhắc|nhac)(?: (?:mình|tôi|tui|minh|toi))?\\s");

    // money
    public static final Pattern HAS_WORD = Pattern.compile("(?U).*\\p{L}{2,}.*");

    /** “uống thuốc 8h và 20h, còn 30 viên”: vẫn là một việc. */
    public static final Pattern JUST_ANOTHER_HOUR = Pattern.compile("^\\d{1,2} ?(?:h|gio|:) ?\\d{0,2}(?: (?:sang|trua|chieu|toi))?\\s*,.*\\b(?:vien|goi|ong|ml|giot|lan)\\b.*");

    private ClauseSplitterPatterns() {
    }
}
