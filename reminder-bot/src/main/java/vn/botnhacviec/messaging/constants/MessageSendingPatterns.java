package vn.botnhacviec.messaging.constants;

import java.util.regex.Pattern;

/** Mẫu câu MessageSendingService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MessageSendingPatterns {

    // resolveChoice
    public static final Pattern ONE_DIGIT = Pattern.compile("[1-9]");

    /** Nút sửa nhanh dưới khoản vừa ghi. */
    public static final String SHORTCUT_PREFIX = "entry:";

    private MessageSendingPatterns() {
    }
}
