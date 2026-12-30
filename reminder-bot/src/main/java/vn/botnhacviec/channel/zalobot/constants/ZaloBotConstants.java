package vn.botnhacviec.channel.zalobot.constants;

/** Đường dẫn, giới hạn và mã lỗi của Zalo Bot Platform (đối chiếu tài liệu 30/12/2026). */
public final class ZaloBotConstants {

    public static final String PATH = "/webhook/zalo-bot";
    public static final String SECRET_HEADER = "X-Bot-Api-Secret-Token";
    public static final int MIN_SECRET = 8;
    public static final int MAX_SECRET = 256;
    public static final int MAX_TEXT = 2000;
    public static final String TEXT_EVENT = "message.text.received";
    public static final String PRIVATE_CHAT = "PRIVATE";

    public static final int INVALID_CHAT = 410;
    public static final int INTERNAL_ERROR = 403;
    public static final int TIMED_OUT = 408;
    public static final int MAINTENANCE = 503;

    public static final String MISSING_SECRET = "ZALO_BOT_ENABLED=true cần ZALO_BOT_WEBHOOK_SECRET dài 8 đến 256 ký tự";
    public static final String NEEDS_HTTPS = "ZALO_BOT_ENABLED=true cần APP_BASE_URL dạng https://";
    public static final String EMPTY_RESPONSE = "phản hồi rỗng";

    private ZaloBotConstants() {
    }
}
