package vn.botnhacviec.channel.zalo;

/** Lỗi khi gọi Zalo API. */
public class ZaloApiException extends RuntimeException {

    private final int errorCode;
    private final boolean network;

    public ZaloApiException(int errorCode, String message, boolean network) {
        super("Zalo " + (network ? "network error" : errorCode) + ": " + message);
        this.errorCode = errorCode;
        this.network = network;
    }

    public int errorCode() {
        return errorCode;
    }

    public boolean isNetwork() {
        return network;
    }
}
