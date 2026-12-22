package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyWords dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyWordsPatterns {

    public static final Pattern WORD = Pattern.compile("\\S+");
    public static final Pattern CONTEXT = Pattern.compile("\\b(?:an|uong|mua|ban|chi|thu|tra|vay|muon|thieu|no|luong|thuong|nhan|taxi|ca phe|cf|xang|grab|tieu|xai|phi|com|bun|pho|banh|doi|sua|nham|het|ton|mat|gia"
            + "|dong|tien|cho|nhau|di cho|coc|chuyen khoan|ck|lai|hoan|sieu thi|bim|thuoc|ung|gop|nap|bieu|mung|duoc|khach)\\b");

    // expand
    public static final Pattern CHI = Pattern.compile("^chi ");
    public static final Pattern NHE_NHA_THOI_CO = Pattern.compile("(?iuU)\\d+đ(?: (?:nhé|nha|thôi|cơ|chứ|ạ|đi))*");
    public static final Pattern CHI_TIEU_CONG_VOI = 
            Pattern.compile("(?U)^chỉ (?!tiêu|chi).*|.*\\b(?:cộng với|trừ đi|nhân với|chia cho|bằng mấy)\\b.*");
    public static final Pattern TR_DONG_NGHIN_NGAN = Pattern.compile("\\d(?:k|tr|đ|₫)|\\d (?:k|đ|đồng|nghìn|ngàn|triệu)\\b");
    public static final Pattern DONG = Pattern.compile("đồng|đ");

    // small
    public static final Pattern SMALL_PATTERN = Pattern.compile("\\d{1,3}");
    public static final Pattern TRAM = Pattern.compile("trăm|tram");
    public static final Pattern SMALL_PATTERN_2 = Pattern.compile("\\d{2}");
    public static final Pattern LINH_LE = Pattern.compile("linh|lẻ");
    public static final Pattern CHUC_MUOI = Pattern.compile("chục|chuc|mươi");
    public static final Pattern MUOI_CHUC = Pattern.compile("mươi|chục");
    public static final Pattern MOT_TU_LAM_NHAM = Pattern.compile("mốt|tư|lăm|nhăm");

    // amount
    public static final Pattern CU_TRIEU = Pattern.compile("củ|triệu");
    public static final Pattern AMOUNT_PATTERN = Pattern.compile(".*\\d");
    public static final Pattern TR_TRIEU = Pattern.compile("\\d{1,3}(?:tr|triệu)");
    public static final Pattern HET_TON_MAT_TOI = Pattern.compile("hết|tốn|mất|toi|giá|tầm|khoảng");
    public static final Pattern CU_CHEO_TOI = Pattern.compile("củ|chẹo|tỏi");

    // last
    public static final Pattern NHE_NHA_NGHEN_HA = Pattern.compile("nhé|nha|nhe|nghen|hà|ạ|thôi|rồi|r|đồng|đó|luôn|nè|chứ|cơ|hen|đấy|mới|đúng|tiền");

    private MoneyWordsPatterns() {
    }
}
