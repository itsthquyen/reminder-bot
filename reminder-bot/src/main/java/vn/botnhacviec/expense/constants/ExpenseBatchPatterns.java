package vn.botnhacviec.expense.constants;

import java.util.regex.Pattern;

/** Mẫu câu ExpenseBatchService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ExpenseBatchPatterns {

    public static final Pattern SEPARATOR = Pattern.compile("(?iuU)\\s+(?:và|va|với|voi|rồi|roi|&)\\s+|;\\s*|,\\s+|(?<=\\p{L}{2}),(?=\\d)");
    public static final Pattern PERIOD_LABEL = Pattern.compile("(?iuU)^(sáng|trưa|tối|sang|trua|toi)\\s+(?:(?:tôi|mình|toi|minh)\\s+)?(?:ăn|an)(?=\\s|$)");

    // preview
    public static final Pattern HUY_THOI_BO_QUA = Pattern.compile("huy|thoi|bo qua");
    public static final Pattern NHAC_DAT_LICH_HEN = 
            Pattern.compile("(?s).*(?:\\b(?:nhac|dat lich|hen gio|luu|ghi|note|tim|sua|xoa|tong chi|bao nhieu)\\b|\\?).*");
    public static final Pattern ENDING_STOPS = Pattern.compile("[.!]+$");

    // editDraft
    public static final Pattern SUA_DONG_THU_NHAT = Pattern.compile("^sua dong (?:thu )?(nhat|hai|ba|[1-9][0-9]?) (?:thanh )?(.+)$");

    /** Vay mượn, chuyển khoản không được đoán là khoản chi. */
    public static final Pattern BORROWED = Pattern.compile("\\b(?:vay|muon|no|chuyen|ck|gui|dua|tra|rut|nap|tien)\\b");

    private ExpenseBatchPatterns() {
    }

    /** Ba nút dưới danh sách chờ ghi: ghi khoản mới, ghi tất cả, hủy. */
    public static Pattern answers(String token) {
        return Pattern.compile("batch:(?:new|all|no):" + Pattern.quote(token));
    }
}
