package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu MessageSendingService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class MessageSendingPatterns {

    // resolveChoice
    public static final Pattern RESOLVE_CHOICE_PATTERN = Pattern.compile("[1-9]");

    private MessageSendingPatterns() {
    }
}
