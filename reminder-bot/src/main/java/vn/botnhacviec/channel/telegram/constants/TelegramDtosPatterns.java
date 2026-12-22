package vn.botnhacviec.channel.telegram.constants;

import java.util.regex.Pattern;

/** Mẫu câu TelegramDtos dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TelegramDtosPatterns {

    // isImage
    public static final Pattern PNG_JPE_WEBP_GIF = Pattern.compile("(?i).*\\.(png|jpe?g|webp|gif)");
    public static final Pattern IMAGE_PNG_JPE_WEBP = Pattern.compile("(?i)image/(png|jpe?g|webp|gif)");

    private TelegramDtosPatterns() {
    }
}
