package vn.botnhacviec.personalfile.constants;

import java.util.regex.Pattern;

/** Mẫu câu DocumentTextExtractor dùng để nhận ý. Biên dịch sẵn một lần. */
public final class DocumentTextExtractorPatterns {

    // extract
    public static final Pattern XL_SHAREDSTRINGS_WORKSHEETS_SHEET = Pattern.compile("xl/(sharedStrings|worksheets/sheet\\d+)\\.xml");

    private DocumentTextExtractorPatterns() {
    }
}
