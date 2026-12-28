package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu SpendingText dùng để nhận ý. Biên dịch sẵn một lần. */
public final class SpendingTextPatterns {

    public static final Pattern DATE = Pattern.compile("(?<!\\S)((?:(?:sang|trua|chieu|toi|dem) )?hom (?:nay|qua|kia)|(?:sang|trua|chieu|toi|dem) (?:nay|qua)|(?:ngay )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?)(?!\\S)");
    public static final Pattern PERIOD = Pattern.compile("\\bthang (nay|truoc|\\d{1,2})(?:/(\\d{4}))?(?![\\d/])");
    public static final Pattern MILLIONS_AND_THOUSANDS = Pattern.compile(
            "(?iuU)\\b(\\d{1,6}) *(?:tr|trieu|triệu) *(?:(\\d{1,3}) *(?:k|nghin|ngan|nghìn|ngàn)|(\\d{3}))(?: *(?:dong|đồng|vnd|đ|d|₫))?\\b");
    public static final Pattern MONEY = Pattern.compile("(?<![\\p{L}\\d.,+/-])"
            + "(\\d{1,3}(?:\\.\\d{3})+|\\d{1,3}(?:,\\d{3})+|\\d+(?:[.,]\\d{1,2})?)"
            + "(?:\\s*(trieu|tr|nghin|ngan|k|dong|vnd|d|₫)(?:\\s*(?:dong|vnd|d|₫))?)?(?![\\p{L}\\d/]|[.,]\\d)");
    public static final Pattern COUNT = Pattern.compile("\\b\\d{1,3}\\s*(?:to|bat|dia|ly|coc|chai|lon|suat|phan|cai|goi|hop|bich|tui|qua|kg|lit|ve|dem|nguoi|chiec|cu|banh|o banh|lan|cuoc|don|chuyen|km|tieng|buoi|ca|job|bai|san pham)\\b");
    public static final Pattern PREFIX = Pattern.compile("^(?:toi |minh |tui |t )?(?:vua |da |moi )?(?:chi tieu|chi|tieu|ton|het|tra(?! (?:sua|da|dao|chanh|tac|quat)\\b)|mat)(?:\\s+het)?(?:\\s*:\\s*|\\s+)");
    public static final Pattern REPORT = Pattern.compile("\\b(?:chi tieu|da chi|da tieu|tieu het|tong chi|bao cao chi|tong hop chi|chuyen nay|ca chuyen|chuyen vua roi|chuyen #\\d+|so chi tieu|khoan chi|tieu bao nhieu|chi bao nhieu|het bao nhieu)\\b");
    public static final String ENDPOINT = "(?:ngay )?(?:\\d{1,2}/\\d{1,2}(?:/\\d{4})?|hom (?:nay|qua|kia))";
    public static final Pattern RANGE = Pattern.compile("(?<!\\S)(?:tu )?(" + ENDPOINT
            + ")(?: (?:den|toi) (?:het )?|\\s*[-–—]\\s*)(" + ENDPOINT + ")(?=[\\s,.:;?!]|$)");

    // normalizeMoney
    public static final Pattern QUA_BUA_CHAY_KIEM = Pattern.compile("(?iuU)^(?:qua|bữa qua|bua qua) (?=chạy |chay |kiếm |kiem |thu |lương |luong )");
    public static final Pattern TRAM_NGHIN_NGAN = Pattern.compile("(?iuU)\\b(\\d{1,6}) *trăm *(?:nghìn|ngàn|k)\\b");
    public static final Pattern CU_DONG_NHA_NHE = Pattern.compile("(?iuU)\\b(\\d{1,6}(?:[.,]\\d{1,2})?) *củ(?=\\s*(?:đồng|nha|nhé|[.!?]|$))");
    public static final Pattern TRAM_RUOI = Pattern.compile("(?iuU)\\b([1-9]\\d{0,4}) *(?:trăm|tram) +(?:rưỡi|ruoi)\\b");
    public static final Pattern NGHIN_NGAN_RUOI = Pattern.compile("(?iuU)\\b(\\d{1,6}) *(?:nghìn|ngàn|nghin|ngan|k) +(?:rưỡi|ruoi)\\b");
    public static final Pattern TRIEU_TR_CU_RUOI = Pattern.compile("(?iuU)\\b(\\d{1,6}) *(?:triệu|trieu|tr|củ) +(?:rưỡi|ruoi)\\b");
    public static final Pattern NO_TRA_LUONG_VAY = Pattern.compile(".*\\b(?:no|tra|luong|vay|thuong)\\b.*\\d+ chai[.!?]*$");
    public static final Pattern CHAI = Pattern.compile("(?iuU)\\b(\\d{1,6}) +chai(?=[.!?]*$)");
    public static final Pattern TR = Pattern.compile("(?iuU)\\b(\\d+)tr(\\d{1,2})\\b");

    // reportRange
    public static final Pattern TUAN_NAY_TRUOC = Pattern.compile(".*\\btuan (nay|truoc)\\b.*");
    public static final Pattern TU_NGAY_DEN_HET = Pattern.compile(".*\\b(?:tu (?:ngay )?\\d+/\\d+.*\\bden|den (?:het )?(?:ngay )?\\d+/\\d+)\\b.*");
    public static final Pattern NGAY = Pattern.compile("^ngay ");
    public static final Pattern REPORT_RANGE_PATTERN = Pattern.compile("\\d+/\\d+");
    public static final Pattern REPORT_RANGE_PATTERN_2 = Pattern.compile("\\d+/\\d+/\\d{4}");

    // parse
    public static final Pattern PARSE_PATTERN = Pattern.compile(".*[.,].*|[1-9]\\d{3,7}");
    public static final Pattern PARSE_PATTERN_0 = Pattern.compile("0\\d+|\\d{9,}");

    // clear
    public static final Pattern CLEAR_PATTERN = Pattern.compile("[1-9]\\d{3,7}|\\d{1,3}(?:[.,]\\d{3})+");

    // parseAmount
    public static final Pattern PARSE_AMOUNT_PATTERN = Pattern.compile("\\d{1,3}([.,]\\d{3})+");
    public static final Pattern DONG_VND = Pattern.compile("dong|d|vnd|₫");
    public static final Pattern PARSE_AMOUNT_PATTERN_2 = Pattern.compile(".*[.,].*[.,].*");

    // cleanLabel
    public static final Pattern MINH_TOI_TUI_TO = Pattern.compile("(?iuU)^(?:(?:mình|minh|tôi|tui|tớ|t|em|vừa|vua|đã|da|mới|moi)\\s+)+");
    public static final Pattern HET_NHE_NHA_ROI = 
            Pattern.compile("(?iuU)\\s+(?:hết|het|nhé|nhe|nha|ạ|rồi|roi|nhá|thôi|thoi)(?:\\s+(?:nhé|nhe|nha|ạ))?$");

    private SpendingTextPatterns() {
    }
}
