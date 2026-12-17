package vn.botnhacviec.channel;

/** Lỗi khi gửi tin qua nền tảng. */
public class ChannelException extends RuntimeException {

    public enum Kind {
        /** Người dùng đã chặn bot / không còn nhắn được. Không thử lại. */
        BLOCKED,
        /** Ngoài khung được phép nhắn (Zalo/Messenger). Thử kênh khác. */
        OUTSIDE_WINDOW,
        /** Lỗi tạm thời (mạng, quá tải). Thử lại sau. */
        TEMPORARY,
        /** Lỗi khác (sai cấu hình, dữ liệu sai…). */
        PERMANENT
    }

    private final Kind kind;

    public ChannelException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public ChannelException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
