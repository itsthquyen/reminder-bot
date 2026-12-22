package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ChatInputParser dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ChatInputParserPatterns {

    public static final Pattern CLOCK = Pattern.compile("^(\\d{1,2})(?:\\s*(?::|h|g|giờ)\\s*(\\d{1,2})?)?$");

    private ChatInputParserPatterns() {
    }
}
