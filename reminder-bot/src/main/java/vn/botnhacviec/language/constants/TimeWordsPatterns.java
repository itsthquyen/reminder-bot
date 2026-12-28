package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu TimeWords dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TimeWordsPatterns {

    public static final String F = "(?iuU)";
    public static final String N = "(?:không|một|mốt|hai|ba|bốn|tư|năm|lăm|nhăm|sáu|bảy|bẩy|tám|chín|mười|mươi)";
    public static final String NUM = "(" + N + "(?: " + N + ")*)(?![\\p{L}\\d])";
    public static final String WD = "(?:(?:thứ|thu) ?(?:[2-7]|hai|ba|tư|năm|sáu|bảy)|t[2-7]|chủ nhật|chu nhat|cn)";
    public static final String CLOCK = "\\d{1,2}(?:[:hg]\\d{0,2}| giờ(?: \\d{1,2}| rưỡi)?)(?: (?:sáng|trưa|chiều|tối|đêm))?(?: (?:nay|mai|mốt|ngày mai|hôm nay))?";
    // ------------------------------------------------------------------ ngày lễ, âm lịch

    public static final String AL = "(?:âm lịch|âm|al)";
    public static final Pattern YEARLY = Pattern.compile(F + "\\b(?:năm nào cũng|hàng năm|hằng năm|mỗi năm)\\b");
    public static final Pattern MONTHLY = Pattern.compile(F + "\\b(?:hàng tháng|hằng tháng|mỗi tháng|tháng nào cũng)\\b|\\b(?:mỗi|hàng|hằng|cứ)(?: tới| đến)?(?= (?:ngày )?rằm\\b)|(?<=\\brằm )nào cũng\\b");
    public static final Pattern TET = Pattern.compile(F + "\\b(?:(?:mùng|mồng|mung|mong|ngày) )?(\\d{1,2}) (?:tết|tet)\\b");
    public static final Pattern EVE = Pattern.compile(F + "\\b(?:đêm )?giao thừa\\b");
    public static final Pattern RAM = Pattern.compile(F + "\\b(?:ngày )?rằm(?: tháng (giêng|chạp|\\d{1,2}))?(?: (?:tháng )?(?:này|tới|sắp tới))?(?: " + AL + ")?(?![\\p{L}\\d])");
    public static final Pattern SOLAR_DAY = Pattern.compile(F + "\\b(?:hôm nay|mai|mốt|ngày kia|thứ (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|chủ nhật|\\d{1,2}/\\d{1,2}(?! ?" + AL + "))(?![\\p{L}\\d])");
    public static final Pattern NAMED = Pattern.compile(F + "\\b(?:(?:mùng|mồng|ngày) )?(\\d{1,2})(?: tháng)? (chạp|giêng)\\b");
    public static final Pattern DATED = Pattern.compile(F + "\\b(?:(?:mùng|mồng|ngày) )?(\\d{1,2})(?: tháng |/|-)(\\d{1,2}) ?" + AL + "(?![\\p{L}\\d])");
    public static final Pattern FIRST = Pattern.compile(F + "\\b(?:mùng|mồng) (\\d{1,2}) " + AL + "(?![\\p{L}\\d])");
    public static final String ONE = "(?:ngày )?(?:mùng|mồng) 1(?: " + AL + ")?";
    public static final String FULL = "(?:ngày )?rằm(?: " + AL + ")?";
    public static final String AND = " ?(?:,|và|với|cùng|\\+) ?";
    public static final Pattern BOTH_MOONS = Pattern.compile(F + "\\b(?:" + ONE + AND + FULL + "|" + FULL + AND + ONE + ")(?![\\p{L}\\d])");
    /** "2 tuần một lần", "cách tuần" kèm một ngày cụ thể. */
    public static final Pattern EVERY_WEEKS = Pattern.compile(F + "\\b(?:cách tuần|(\\d|hai|ba|bốn) tuần (?:một|1) lần)\\b");
    public static final Pattern LEFTOVER = Pattern.compile(F + "(?:^(?:tháng (?:\\d|" + N + ")|với |rằm|noel|tết nhắc|hôm qua|mỗi |hàng |hằng |kém )"
            + "|\\b" + N + " tháng (?:\\d|" + N + "\\b)|\\bnào cũng\\b|\\b(?:hàng|hằng) (?:tuần|tháng|năm)\\b|\\bcách tuần\\b|\\btháng một lần\\b|\\btuần một lần\\b"
            + "|\\b(?:giờ|h) kém\\b|\\bkém (?:\\d|" + N + "\\b)|\\blúc " + N + "\\b)");

    // number
    public static final Pattern MOT_TU_LAM_NHAM = Pattern.compile("mốt|tư|lăm|nhăm");

    // normalize
    public static final Pattern OM_UM_AM = Pattern.compile(F + "(?:^|(?<=[ ,]))(?:ờm?|ừm|ậm ừ)[, ]+");
    public static final Pattern KHONG_NHAM_QUEN_PHAI = 
            Pattern.compile(F + "\\b" + CLOCK + ",? (?:à không|à nhầm|à quên|không phải|nhầm|ý (?:mình |tôi )?là|à)[, ]+(?=" + CLOCK + ")");
    public static final Pattern NUA = Pattern.compile("nữa  ?nữa");
    public static final Pattern TAM_KHOANG_CHUNG_CO = Pattern.compile(F + "\\b(?:tầm|khoảng|chừng|cỡ|độ|đúng|trước) (?=\\d{1,2}(?:h|g|:| giờ| rưỡi))");
    public static final Pattern TI_NUA_LAT_CHUT = Pattern.compile(F + "\\b(?:tí nữa|lát nữa|chút nữa|tẹo nữa|lát)(?= .*\\d)[, ]+");
    public static final Pattern TI_NUA_LAT_CHUT_2 = 
            Pattern.compile(F + "\\b(?:tí nữa|lát nữa|chút nữa|tẹo nữa|tí|lát)(?: tầm| khoảng| chừng| độ)? (\\d{1,3}) ?(phút|p|tiếng)(?! ?\\d)(?: nữa)?\\b");
    public static final Pattern NORMALIZE_PATTERN_2 = Pattern.compile(" {2,}");

    // holidays
    public static final Pattern DEM_NGAY_DIP_LE = 
            Pattern.compile(F + "\\b(?:đêm |ngày |dịp |lễ )?(?:noel|nô en|giáng sinh)\\b(?= .*(?:nhắc|\\d))(?!.*\\b\\d{1,2}/\\d)");
    public static final Pattern NGAY_CUOI_THANG_SAU = 
            Pattern.compile(F + "(?<!ngày )\\bcuối tháng(?! (?:sau|tới|này|trước|nào|\\d{1,2}(?!\\d|h|g|:| giờ)))\\b");

    // twoLunarDays
    public static final Pattern MUNG_MONG_1_MOT = 
            Pattern.compile(F + ".*(?:mùng|mồng) (?:1|một)\\b.*\\brằm\\b.*|.*\\brằm\\b.*(?:mùng|mồng) (?:1|một)\\b.*");

    // repeats
    public static final Pattern VOI_CUNG = Pattern.compile(F + "\\b(" + WD + ") (?:với|cùng|voi) (?=" + WD + "\\b)");
    public static final Pattern MOI_HANG_SANG_TRUA = 
            Pattern.compile(F + "\\b(?:mỗi|hàng|hằng) (sáng|trưa|chiều|tối) (?:trừ|tru) (?:thứ 7(?: và|,)? (?:chủ nhật|cn)|t7(?: và|,)? cn|cuối tuần)\\b");
    public static final Pattern MOI_HANG_SANG_TRUA_2 = 
            Pattern.compile(F + "\\b(?:mỗi|hàng|hằng) (sáng|trưa|chiều|tối) (?:trừ|tru) (?:chủ nhật|cn)\\b");
    public static final Pattern NAM_NAO_CUNG = Pattern.compile(F + "\\bnăm nào cũng\\b");
    public static final Pattern TUAN_NAO_CUNG = Pattern.compile(F + "\\b(" + WD + ") (?:tuần|tuan) (?:nào|nao) (?:cũng|cung)\\b");

    // refusal
    public static final Pattern HAI_BA_BON_SAU = Pattern.compile(F + "\\b(\\d{1,2}|hai|ba|bốn|sáu) (?:tháng|thang) (?:một|mot|1) (?:lần|lan)\\b");
    public static final Pattern NGAY_VOI_VA_HANG = 
            Pattern.compile(F + "\\bngày (\\d{1,2}) (?:với|và|,) (?:ngày )?(\\d{1,2}) (?:hàng|hằng|mỗi) tháng\\b");
    public static final Pattern HOM_QUA_KIA_TOI = Pattern.compile(F + ".*\\b(?:hôm qua|hôm kia|hom qua|tối qua|sáng qua)\\b.*");
    public static final Pattern GIO = Pattern.compile(F + ".*\\d{1,2} ?(?:h|giờ|:).*");
    public static final Pattern MOI_HANG_CU_TU = Pattern.compile(F + "\\b(?:mỗi|hàng|hằng|cứ|từ|nào cũng|hoặc|hay)\\b");
    public static final Pattern GIO_2 = Pattern.compile(F + "\\b\\d{1,2}(?:h\\d{0,2}|:\\d{2}| giờ)(?![\\p{L}\\d])");
    public static final Pattern MAI_MOT_BUA_NAO = 
            Pattern.compile(F + ".*\\b(?:mai mốt|bữa nào|hôm nào|khi nào|lúc nào) .*(?:rảnh|tiện).*|.*\\b(?:khi nào|lúc nào|bữa nào) (?:rảnh|tiện).*");

    private TimeWordsPatterns() {
    }
}
