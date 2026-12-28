package vn.botnhacviec.budget.constants;

import java.util.regex.Pattern;

/** Mẫu câu BudgetService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class BudgetPatterns {

    public static final String ALL="Tất cả";
    public static final Pattern RULE=Pattern.compile("^(?:lan nao |tu nay )?(.+?) (?:cung xep|xep vao|thuoc nhom|luon la) (.+)$");
    public static final Pattern LIMIT=Pattern.compile("^(?:dat |doi |cap nhat )?(?:ngan sach|han muc)(?: (.*))?$");
    public static final String STALE="Hạn mức hoặc quy tắc đã thay đổi. Hãy kiểm tra lại.";

    // category
    public static final Pattern NOT_CATEGORY_CHARS = Pattern.compile("[^a-z0-9]+");

    // categoryName
    public static final Pattern TAT_CA_TONG_CHI = Pattern.compile("tat ca|tong|chi tieu|chung");

    // handle
    public static final Pattern ENDING_PUNCTUATION = Pattern.compile("[.!?]+$");
    public static final Pattern XAC_NHAN_DONG_OK = Pattern.compile("xac nhan|dong y|ok");
    public static final Pattern BO_QUY_TAC_1 = Pattern.compile("bo quy tac #?[0-9]{1,18}");
    public static final Pattern HANDLE_PATTERN_1_39 = Pattern.compile("[\\p{L}][\\p{L} ]{1,39}");
    public static final Pattern TRA_NO_THU_CHI = Pattern.compile(".*\\b(tra|no|thu|chi|huy|nhac|luong|xoa|sua|xac nhan|dong y)\\b.*");
    public static final Pattern BO_NGAN_SACH_HAN = Pattern.compile("bo (?:ngan sach|han muc)(?: .*)?");
    public static final Pattern THANG_NAY = Pattern.compile(" thang nay$");
    public static final Pattern BO_NGAN_SACH_HAN_2 = Pattern.compile("^bo (?:ngan sach|han muc) *");
    public static final Pattern THANG_NAY_TRUOC = Pattern.compile("\\bthang (nay|truoc)\\b");
    public static final Pattern LA_THANH = Pattern.compile(" (la|thanh)$");
    public static final Pattern CON_BAO_NHIEU_BN = Pattern.compile("(?:con )?(?:bao nhieu|bn)(?: tien)?$");
    public static final Pattern THE_CON_THANG_TRUOC = Pattern.compile("(?:the |con )?thang (truoc|nay)|con bao nhieu(?: tien)?");
    public static final Pattern NEU_MUA_CHI_TIEU = Pattern.compile("neu (?:mua|chi|tieu) .*");

    private BudgetPatterns() {
    }
}
