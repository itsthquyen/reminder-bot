package vn.botnhacviec.planner.constants;

import java.util.regex.Pattern;

/** Mẫu đọc câu trả lời trong menu /plan. Trừ khi ghi khác, khớp trên chữ đã bỏ dấu. */
public final class PlannerTalkPatterns {

    /** Chữ gốc. Nhóm 1 là phần sau /plan. */
    public static final Pattern PLAN = Pattern.compile("(?is)^/plan(?:@\\w+)?(?:\\s+(.*))?$");
    public static final Pattern STOP_WORDS = Pattern.compile("thoi|huy|dung lai|thoat");
    public static final Pattern SKIP_WORDS = Pattern.compile("bo qua|khong|khong co|khong can");
    public static final Pattern ONE_DIGIT = Pattern.compile("[1-9]");
    public static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d)}");
    /** Ký tự có nghĩa riêng trong lệnh /plan. */
    public static final Pattern RESERVED = Pattern.compile("[|\\r\\n]+");
    public static final Pattern RESERVED_IN_LIST = Pattern.compile("[,:]+");

    public static final Pattern AHEAD = Pattern.compile("\\+\\d{1,4}");
    public static final Pattern ISO_DAY = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    public static final Pattern DAY_MONTH = Pattern.compile("(?:ngay )?(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{4}))?");
    public static final Pattern MONTH = Pattern.compile("(?:thang )?(\\d{1,2})(?:[/-](\\d{4}))?");
    public static final Pattern ISO_MONTH = Pattern.compile("(\\d{4})-(\\d{2})");
    public static final Pattern BARE_HOUR = Pattern.compile("(\\d{1,2})(?:\\s*(?:h|gio))?");

    public static final Pattern MINUTES = Pattern.compile("(\\d{1,4})\\s*(?:p|ph|phut)?");
    public static final Pattern HOURS = Pattern.compile("(\\d{1,2}|mot|nua)\\s*(?:h|tieng|gio)(?:\\s*(?:(ruoi)|(\\d{1,2})\\s*(?:p|ph|phut)?))?");
    public static final Pattern COUNT = Pattern.compile("(\\d{1,9})(?: .{1,10})?");
    public static final Pattern GROUPED = Pattern.compile("\\d{1,3}(?:[.,]\\d{3})+");
    /** “50” khi nói về tiền thường là 50 nghìn, nên phải hỏi lại. */
    public static final Pattern TOO_SMALL = Pattern.compile("\\d{1,3}(?:d)?");
    public static final Pattern MILLION_AND = Pattern.compile("(\\d+)tr(\\d|\\d{3})");

    /** Chữ gốc: “đóng gói trước 1 ngày”, “đồ ăn 350k”, “trứng 4 quả”. */
    public static final Pattern PAIR = Pattern.compile("(?iu)^(.+?)(?:\\s+trước)?\\s+(\\d[\\d.,]*\\s*?\\p{L}*?)(?:\\s+ngày)?$");

    /** Hai mốc cùng ngày, một mốc và một ngày ở dạng máy đọc. */
    public static final Pattern ISO_RANGE = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})T(\\d{2}:\\d{2}) → \\1-\\2-\\3T(\\d{2}:\\d{2})");
    public static final Pattern ISO_MOMENT = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})T(\\d{2}:\\d{2})(?::\\d{2})?");
    public static final Pattern ISO_DATE = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");

    private PlannerTalkPatterns() {
    }
}
