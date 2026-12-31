package vn.botnhacviec.language.constants;

import java.util.regex.Pattern;

/** Mẫu câu PhraseMasker dùng để nhận ý. Biên dịch sẵn một lần. */
public final class PhraseMaskerPatterns {

    // mask
    public static final Pattern LONG_NUMBER = 
            Pattern.compile("(?<![\\d/.,-])(?![1-9]\\d{0,2}(?:[.,]\\d{3})+(?![\\d.]))\\+?\\d(?:[ .-]?\\d){7,}(?![\\d/])");
    public static final Pattern ACCOUNT_TAG = Pattern.compile("(?U)@\\w+");
    public static final Pattern EMAIL = Pattern.compile("[\\p{L}\\d._%+-]+@[\\p{L}\\d.-]+\\.\\p{L}{2,}");
    public static final Pattern HTTPS_WWW = Pattern.compile("(?iu)\\bhttps?://\\S+|\\bwww\\.\\S+");
    public static final Pattern NAME_INSIDE = Pattern.compile("(?U)(?<=[\\p{L}\\d,;:)\\]”\"] )\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)*");
    /** Tên ứng dụng, chữ viết tắt: không phải người, và che đi thì câu mất nghĩa. */
    private static final String APP = "(?:AI|SMS|OTP|QR|PDF|USD|VND|SJC|Zalo|Telegram|Android|IPhone|Google|Apple|Excel|MacroDroid|SePay|Claude|Haiku|Opus|VnExpress)";
    public static final Pattern NOT_A_PERSON = Pattern.compile(APP + "(?: " + APP + ")*");
    public static final Pattern NO_TRA_MUON_VAY = Pattern.compile("(?U)^\\p{Lu}\\p{L}+(?= (?:nợ|trả|mượn|vay|thiếu|ứng|đưa|gửi) )");

    private PhraseMaskerPatterns() {
    }
}
