package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu VietnameseTimeParser dùng để nhận ý. Biên dịch sẵn một lần. */
public final class VietnameseTimeParserPatterns {

    // Ranh giới từ: trước/sau không phải chữ hoặc số
    public static final String B = "(?<![\\p{L}\\d])";
    public static final String E = "(?![\\p{L}\\d])";
    public static final String PERIOD = "(sang|trua|chieu|toi|dem|khuya)";
    public static final String WD = "(?:thu\\s*([2-7])|thu\\s+(hai|ba|tu|nam|sau|bay)|t([2-7])|(chu\\s*nhat|cn))";
    public static final Pattern WD_TOKEN = Pattern.compile(B + WD + E);
    public static final Pattern WD_NEXT = Pattern.compile(
            "(?:\\s*[,&/\\-]\\s*|\\s+va\\s+|\\s+)(?:" + B + WD + E + "|" + B + "([2-7])(?!\\d|:|\\s*(?:gio|h|g)(?![\\p{L}]))" + E + "|(?<=[ ,])(?:(hai|ba|tu|nam|sau|bay))"+E+")");
    public static final Pattern REMIND_BEFORE_1 = Pattern.compile(B + "nhac\\s+truoc\\s+(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan)" + E);
    public static final Pattern REMIND_BEFORE_2 = Pattern.compile(B + "truoc\\s+(\\d{1,3})\\s*(phut|tieng|ngay|tuan)" + E);
    public static final Pattern REL_SAU = Pattern.compile(B + "sau\\s+(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan|thang)(\\s+ruoi)?(?:\\s+nua)?" + E);
    public static final Pattern REL_COMBINED = Pattern.compile(B+"(sau )?(\\d{1,3}) *(?:tieng|gio|h) *(\\d{1,2}) *(?:phut|p)?( nua|nua)?"+E);
    public static final Pattern INTERVAL = Pattern.compile(B+"(?:cu|moi|cach) (\\d{1,4}) *(phut|p|tieng|gio|h|ngay|tuan)(?: (?:mot lan|1 lan))?"+E);
    public static final Pattern YEARLY = Pattern.compile(B+"(?:moi|hang) nam(?: vao)?"+E);
    public static final Pattern START_ON = Pattern.compile(B+"(?:bat dau |ke )?tu (?:ngay )?(mai|hom nay|ngay kia|\\d{1,2}/\\d{1,2}(?:/\\d{4})?)"+E);
    public static final Pattern REL_NUA = Pattern.compile(B + "(\\d{1,3})\\s*(phut|p|tieng|gio|h|ngay|tuan|thang)(\\s+ruoi)?\\s+nua" + E);
    public static final Pattern REL_HALF = Pattern.compile(B + "(?:sau\\s+nua\\s+(?:tieng|gio)(?:\\s+nua)?|nua\\s+(?:tieng|gio)\\s+nua)" + E);
    public static final Pattern MONTHLY_1 = Pattern.compile(B + "ngay\\s+(\\d{1,2})\\s+(hang|moi)\\s+thang" + E);
    public static final Pattern MONTHLY_2 = Pattern.compile(B + "(hang|moi)\\s+thang(?:\\s+vao)?\\s+ngay\\s+(\\d{1,2})" + E);
    public static final Pattern MONTHLY_3 = Pattern.compile(B + "(hang|moi)\\s+thang" + E);
    public static final Pattern DAILY = Pattern.compile(B + "(?:(hang|moi)\\s+ngay|ngay\\s+nao\\s+cung|(hang|moi)\\s+(?:buoi\\s+)?" + PERIOD + ")" + E);
    public static final Pattern WEEKLY_ALONE = Pattern.compile(B + "(hang|moi)\\s+tuan" + E);
    public static final Pattern WEEKLY_PREFIX = Pattern.compile(B + "(?:vao\\s+)?(moi|cac)\\s+$");
    public static final Pattern WEEKLY_SUFFIX = Pattern.compile("\\s+(hang|moi)\\s+tuan" + E);
    public static final Pattern DATE_TEXT = Pattern.compile(B + "(?:ngay\\s+)?(\\d{1,2})\\s+thang\\s+(\\d{1,2})(?:\\s+nam\\s+(\\d{4}))?" + E);
    public static final Pattern DATE_SLASH = Pattern.compile(B + "(?:ngay\\s+)?(\\d{1,2})\\s*[/\\-]\\s*(\\d{1,2})(?:\\s*[/\\-]\\s*(\\d{4}|\\d{2}))?" + E);
    public static final Pattern DAY_ONLY = Pattern.compile(B + "ngay\\s+(\\d{1,2})" + E);
    public static final Pattern WD_MODIFIER = Pattern.compile("\\s+(tuan\\s+sau\\s+nua|tuan\\s+sau|tuan\\s+toi|tuan\\s+nay|nay)" + E);
    public static final Pattern DAY_WORD = Pattern.compile(
            B + "(?:(?:buoi\\s+)?" + PERIOD + "\\s+)?(hom\\s+nay|bua\\s+nay|ngay\\s+mai|ngay\\s+kia|mai|mot|nay)" + E);
    public static final Pattern WEEKEND = Pattern.compile(B + "cuoi\\s+tuan(?:\\s+(nay|sau|toi))?" + E);
    public static final Pattern NEXT_WEEK = Pattern.compile(B + "tuan\\s+(sau|toi)" + E);
    public static final Pattern TIME_KEM = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)\\s*kem\\s*(\\d{1,2})(?:\\s*(?:phut|p))?" + E);
    public static final Pattern TIME_RUOI = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)\\s*ruoi" + E);
    public static final Pattern TIME_COLON = Pattern.compile(B + "(\\d{1,2}):(\\d{2})" + E);
    public static final Pattern TIME_HM = Pattern.compile(B + "(\\d{1,2})\\s*(?:gio|h|g)(?:\\s*(\\d{1,2})(?!\\s*/\\s*\\d)(?:\\s*(?:phut|p))?)?" + E);
    public static final Pattern TIME_LUC = Pattern.compile(B + "luc\\s+(\\d{1,2})" + E);
    public static final String SLOT = "(\\d{1,2})(?:h|g| gio|:)(\\d{1,2})?(?: "+PERIOD+")?";
    public static final Pattern SLOT_LIST = Pattern.compile(B+SLOT+"(?: *(?:,|va|&) *"+SLOT+")+"+E);
    public static final Pattern SLOT_ITEM = Pattern.compile(SLOT);
    public static final Pattern PERIOD_AFTER = Pattern.compile("\\s*(?:buoi\\s+)?" + PERIOD + E);
    public static final Pattern PERIOD_BEFORE = Pattern.compile(B + "(?:buoi\\s+)?" + PERIOD + "(?:\\s+luc)?\\s*$");
    public static final Pattern PERIOD_ALONE = Pattern.compile(B + "(?:buoi\\s+)?" + PERIOD + E);
    public static final Pattern WORD = Pattern.compile("\\s*(\\p{L}+)");

    // parse
    public static final Pattern MOI_HANG_TUAN_VAO = Pattern.compile("(?iuU)\\b(?:mỗi|hàng tuần|hằng tuần|vào)\\b");
    public static final Pattern THU_CHU_NHAT_CN = Pattern.compile("(?iuU)\\b(?:thứ|t[2-7]|chủ nhật|cn|mai|mốt|hôm nay|ngày)\\b");
    public static final Pattern HANG_MOI_NAM = Pattern.compile("(?:hàng|hằng|mỗi) năm.*");
    public static final Pattern GOI_CHO_GAP_CHI = Pattern.compile("(?s).*\\b(?:goi|cho|gap|chi|ban|co|em|don|voi|cua)\\s+$");
    public static final Pattern AN_BUA_COM_DO = Pattern.compile("(?s).*\\b(?:an|bua|com|do an|suat an)\\s+$");
    public static final Pattern TRU_THU_CHU_NHAT = Pattern.compile(".*\\b(?:tru thu|tru chu nhat|den het|cho den|am lich|lich am)\\b.*");

    // relativeAfter
    public static final Pattern TUAN_THU_THANG_NAM = Pattern.compile("(?s).*\\b(?:tuần|tuan|thứ|thu|tháng|thang|năm)\\s+$");

    // findWeekdayList
    public static final Pattern VA = Pattern.compile("(?s).*[,/&-].*|.*\\bva\\b.*");

    // content
    public static final Pattern OUTER_PUNCTUATION = Pattern.compile("^[\\s,.;:!?\\-–—]+|[\\s,.;:!?\\-–—]+$");

    private VietnameseTimeParserPatterns() {
    }
}
