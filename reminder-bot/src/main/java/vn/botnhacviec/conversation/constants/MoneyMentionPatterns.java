package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu MoneyMention dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MoneyMentionPatterns {

    public static final Pattern P = Pattern.compile("\\d ?(?:k|tr\\d*k?|trieu|nghin|ngan|d|dong|₫)(?![\\p{L}\\d])");

    private MoneyMentionPatterns() {
    }
}
