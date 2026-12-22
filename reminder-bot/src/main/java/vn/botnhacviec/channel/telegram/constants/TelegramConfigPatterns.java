package vn.botnhacviec.channel.telegram.constants;

import java.util.regex.Pattern;

/** Mẫu câu TelegramConfig dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TelegramConfigPatterns {

    public static final String SECRET_CHARS = "[A-Za-z0-9_-]{16,256}";

    // setup
    public static final Pattern SETUP_PATTERN = Pattern.compile(SECRET_CHARS);

    private TelegramConfigPatterns() {
    }
}
