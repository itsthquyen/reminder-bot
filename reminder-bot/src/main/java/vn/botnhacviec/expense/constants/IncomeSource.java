package vn.botnhacviec.expense.constants;

import vn.botnhacviec.conversation.constants.PlainTalkMessages;
import vn.botnhacviec.conversation.utils.PlainTalkDetector;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.regex.Pattern;

/** Match folded labels at read time so existing receipts need no migration. */
public enum IncomeSource {
    SHOPEE("Shopee", "shopp?ee?(?: ?food| ?express| ?xpress)?|spx(?: express)?|sop pi|so pi|sop pe"),
    GRAB("Grab", "grab(?: ?bike| ?car| ?food| ?express| ?mart)?|grap|grabb"),
    BE("Be", "be ?bike|be ?car|be ?food|be ?delivery|(?:chay|thu|tu|app|cuoc|ben|tien) be"),
    XANH("Xanh SM", "xanh ?sm|gsm"),
    AHAMOVE("Ahamove", "aha ?move"),
    TIKTOK("TikTok", "tik ?tok(?: shop)?"),
    LAZADA("Lazada", "lazada"),
    BONUS("Thưởng", "thuong|bonus"),
    SALARY("Lương", "luong|payroll|tien tang ca|tang ca|tien ot|cong nhat|tien truc"),
    COMMISSION("Hoa hồng", "hoa hong|affiliate|tiep thi lien ket|moi gioi|tien aff|chay aff|commission"),
    FREELANCE("Freelance", "freelancer?|lam them|viec ngoai|job ngoai|part ?time|tien cong|gia su|day them|tien day|nhuan but|tien dich bai|tien viet bai|tien thiet ke|tien lam web|tien edit|tien du an|tien job|viec tay trai"),
    RENT("Cho thuê", "cho thue"),
    INVESTMENT("Đầu tư", "dau tu|co tuc|lai tiet kiem|lai ngan hang|tien lai|lai suat|lai so tiet kiem|lai tien gui"),
    SALES("Bán hàng", "ban hang|ban duoc|doanh thu|chot don|tien ban|kinh doanh|chot so shop|lai ban hang|tien hang|ban online|ban onl"),
    DELIVERY("Giao hàng", "giao hang|chay ship|shipper|chay xe|chay don|tien giao don|chay food|chay app"),
    TIPS("Tiền tip", "tips?|tien bo|khach bo|tien boa|khach boa"),
    SUPPORT("Trợ cấp", "tro cap|phu cap|hoc bong"),
    REFUND("Hoàn tiền", "hoan tien|cashback"),
    GIFT("Quà tặng", "qua tang|cho(?! (?:toi |minh )?(?:xem|biet|hoi))|tang|li xi|mung cuoi|mung tuoi|mung"),
    OTHER("Thu khác", "thu khac");

    public final String title;
    private final Pattern aliases;

    IncomeSource(String title, String aliases) {
        this.title = title;
        this.aliases = words(aliases);
    }

    private static Pattern words(String alternatives) {
        return Pattern.compile("\\b(?:" + alternatives + ")\\b");
    }

    public static IncomeSource find(String folded) {
        for (var source : values()) {
            if (source.aliases.matcher(folded).find()) return source;
        }
        return null;
    }

    public static String category(String label) {
        var source = find(ChatLanguage.fold(label));
        return source == null ? OTHER.title : source.title;
    }

    // “Gia sư” is a job, while “giả sử” introduces a hypothetical transaction.
    public static String intentText(String text) {
        return text.replaceAll("(?iuU)\\bgia sư\\b", "freelance")
                .replaceAll("(?iuU)\\bhoa hong\\b", "affiliate");
    }

    private static final Pattern EARNING = words("thu(?! [2-7]\\b)|doanh thu|kiem|tien vao|tien ve|thuc nhan|nhan duoc|doi soat|tra ve|chay|giao hang duoc|ban duoc"
            + "|bo tui|dut tui|cam ve|ve tay|thuc linh|linh ve|thuc thu|loi duoc|lai duoc|ca ngay duoc|chot ca|het ca|ket ca|ting ting|no tai khoan|cong vao vi"
            + "|(?:grab(?: ?bike| ?food| ?express| ?car| ?mart)?|shopp?ee?(?: ?food| ?express| ?xpress)?|spx|xanh sm|tik ?tok(?: shop)?|lazada|aha ?move) (?:vua |moi |da )?(?:tra|chuyen|ck|ve|cong|ban tien|tra thuong|thanh toan)");
    private static final Pattern COST = words("chi|tieu|mua|dat xe|goi xe|di grab|di be|do xang|xang|phi|ton|tra cho|tra luong|nap tien|sua xe|an|uong|tien dien|tien an|tra ship|cuoc di|tru tien|tru mat|mat tien|bi tru|bi phat|thue gia su|dong tien|dong hoc");
    private static final Pattern WORK = words("freelancer?|lam them|gia su|day them|nhuan but|tien day|job ngoai|viec ngoai|part ?time|tien job|tien viet bai|tien thiet ke|tien lam web|tien edit|tien du an|tien dich bai"
            + "|tang ca|tien ot|tien truc|cong nhat|hoa hong|affiliate|tien aff|commission|co tuc|lai tiet kiem|lai ngan hang|lai tien gui|lai so tiet kiem|tien lai|cho thue|phu cap|hoc bong|bonus|cashback|chot don|tien ban|tien boa|khach bo|khach boa|tien tip|tien giao don");
    private static final Pattern PAY = words("luong|thuong|tip|ban hang|tro cap|li xi");
    private static final Pattern PERIOD = words("hom nay|hom qua|hom kia|tuan|thang|bao nhieu|bn|may tien|chi tiet|thong ke|bao cao|xem|\\d{1,2}/\\d{1,2}");

    private static final Pattern SPENT = words("het(?! ca\\b)|thanh toan cho|tra tien|dat grab|goi grab");
    private static final Pattern DRIVER_RESULT = words("duoc|dc|dk|giao xong|hoan thanh|chot ngay|ve vi|tien cuoc|tien chay|con lai sau phi");
    private static final Pattern GROSS = words("gross|truoc thue|chua tru phi|chua tru xang");

    private static boolean hasCost(String f) {
        // After folding, the last word of “dự án” looks like the expense verb “ăn”.
        return COST.matcher(f.replace("du an", "").replace("sau khi tru phi", "").replace("sau phi", "")).find();
    }

    public static boolean earned(String f) {
        var source = find(f);
        return !hasCost(f)
                && !SPENT.matcher(f).find()
                && (WORK.matcher(f).find()
                || source != null && EARNING.matcher(f).find()
                || (source==GRAB || source==SHOPEE || source==XANH || source==BE || source==AHAMOVE || source==DELIVERY)
                        && DRIVER_RESULT.matcher(f).find());
    }

    private static final Pattern PASS_THROUGH = words("thu ho|cod|ung tien hang|tien ung don|ung ho shop|thu gium|cam ho|tien ung cho shop");
    private static final Pattern PENDING = words("tam tinh|uoc tinh|uoc chung|du kien|trung binh|co the kiem|muc tieu|dang cho|cho thanh toan|cho doi soat|cho duyet|cho giai ngan|dang treo|bi treo|hen tra|hua tra|hoan don|huy don|bung tien|bi quyt|con thieu|chua ve|sap ve|sap nhan|sap duoc|du tinh|tinh ra|neu|khoang|tam|nghe noi|moi buoi|moi cuoc|moi don|moi gio|moi ngay|mot ngay kiem|duoc khong|co duoc ko|bao nhieu|bao nhieu tien|bn");
    private static final Pattern RATE = Pattern.compile("/\\s*(?:buoi|gio|cuoc|don|ca|ngay|tuan|thang|nam|km)\\b");

    public static String holdReason(String f) {
        if (PASS_THROUGH.matcher(f).find())
            return "Chưa ghi. Tiền thu hộ hoặc ứng hộ có thể gồm tiền hàng. Hãy gửi riêng tiền công, ví dụ “chạy Grab được 80k”.";
        if (PlainTalkDetector.isSavedMoney(f))
            return PlainTalkMessages.SAVED_MONEY;
        if (find(f) == null) return null;
        if (PENDING.matcher(f).find() || RATE.matcher(f).find())
            return "Chưa ghi. Hãy gửi số tiền đã nhận, ví dụ “đã nhận 300k tiền dạy thêm”.";
        if (GROSS.matcher(f).find() && !(f.contains(" tru ") && f.contains(" nhan ")))
            return "Chưa ghi. Hãy gửi số thực nhận, ví dụ “lương thực nhận 12tr”.";
        return null;
    }

    public static boolean query(String f) {
        if (find(f) == null || hasCost(f.replace("chi tiet", ""))) return false;
        return EARNING.matcher(f).find() || DRIVER_RESULT.matcher(f).find() || PERIOD.matcher(f).find() &&
                (WORK.matcher(f).find() || PAY.matcher(f).find());
    }

    public static boolean followUp(String f) {
        String name = f.replaceFirst("^(?:the |con |vay )", "").replaceFirst(" thi sao$", "");
        var source = find(name);
        return name.equals("be") || source != null && source.aliases.matcher(name).matches();
    }
}
