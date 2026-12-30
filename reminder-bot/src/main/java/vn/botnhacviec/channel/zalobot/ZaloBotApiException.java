package vn.botnhacviec.channel.zalobot;

/** Lỗi khi gọi Zalo Bot. network là true khi chưa chắc tin đã tới nơi, nên thử lại sau. */
public class ZaloBotApiException extends RuntimeException {

    private final int code;
    private final boolean network;

    public ZaloBotApiException(int code, String message, boolean network) {
        super(message);
        this.code = code;
        this.network = network;
    }

    public int code() {
        return code;
    }

    public boolean isNetwork() {
        return network;
    }
}
