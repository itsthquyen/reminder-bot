package vn.botnhacviec.channel.telegram;

/** Lỗi trả về từ Telegram Bot API (hoặc lỗi mạng khi gọi API). Thông điệp KHÔNG chứa token. */
public class TelegramApiException extends RuntimeException {

    private final int errorCode;
    private final Integer retryAfter;
    private final boolean network;

    public TelegramApiException(int errorCode, String description, Integer retryAfter, boolean network) {
        super("Telegram " + (network ? "network error" : errorCode) + ": " + description);
        this.errorCode = errorCode;
        this.retryAfter = retryAfter;
        this.network = network;
    }

    public int errorCode() {
        return errorCode;
    }

    public Integer retryAfter() {
        return retryAfter;
    }

    public boolean isNetwork() {
        return network;
    }
}
