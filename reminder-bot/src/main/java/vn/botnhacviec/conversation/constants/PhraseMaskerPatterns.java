package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu PhraseMasker dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PhraseMaskerPatterns {

    // mask
    public static final Pattern MASK_PATTERN_7 = 
            Pattern.compile("(?<![\\d/.,-])(?![1-9]\\d{0,2}(?:[.,]\\d{3})+(?![\\d.]))\\+?\\d(?:[ .-]?\\d){7,}(?![\\d/])");
    public static final Pattern MASK_PATTERN = Pattern.compile("(?U)@\\w+");
    public static final Pattern MASK_PATTERN_2 = Pattern.compile("[\\p{L}\\d._%+-]+@[\\p{L}\\d.-]+\\.\\p{L}{2,}");
    public static final Pattern HTTPS_WWW = Pattern.compile("(?iu)\\bhttps?://\\S+|\\bwww\\.\\S+");
    public static final Pattern MASK_PATTERN_3 = Pattern.compile("(?U)(?<=[\\p{L}\\d,;:)\\]”\"] )\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)*");
    public static final Pattern NO_TRA_MUON_VAY = Pattern.compile("(?U)^\\p{Lu}\\p{L}+(?= (?:nợ|trả|mượn|vay|thiếu|ứng|đưa|gửi) )");

    private PhraseMaskerPatterns() {
    }
}
