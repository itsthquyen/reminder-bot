package vn.botnhacviec.channel.telegram.constants;

/** Mẫu câu TelegramWebhookController dùng để nhận ý. Biên dịch sẵn một lần. */
public final class TelegramWebhookApiPatterns {

    public static final String PATH = "/webhook/telegram";
    public static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private TelegramWebhookApiPatterns() {
    }
}
