package vn.botnhacviec.personalfile.constants;

import java.util.regex.Pattern;

/** Mẫu câu DocumentTextExtractor dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DocumentTextExtractorPatterns {

    // extract
    public static final Pattern XL_SHAREDSTRINGS_WORKSHEETS_SHEET = Pattern.compile("xl/(sharedStrings|worksheets/sheet\\d+)\\.xml");

    private DocumentTextExtractorPatterns() {
    }

    /** Dòng tổng tiền trên hóa đơn. */
    public static final Pattern TOTAL_LINE = Pattern.compile("^(?:tong cong|tong tien|thanh tien|can thanh toan|total|tong thanh toan)\\s*[:=]?\\s*([0-9]{1,3}(?:[., ]\\d{3})+|\\d{4,12})\\s*(?:d|vnd|dong|₫)?$");
}
