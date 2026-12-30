package vn.botnhacviec.common.constants;

/** Mã trạng thái HTTP mà bot trả ra hoặc nhận về. */
public final class HttpCodes {

    private HttpCodes() {
    }

    public static final int OK = 200;
    public static final int NOT_MODIFIED = 304;
    public static final int FOUND = 302;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int CONFLICT = 409;
    public static final int CONTENT_TOO_LARGE = 413;
    public static final int UNPROCESSABLE_CONTENT = 422;
    public static final int LOCKED = 423;
    public static final int TOO_MANY_REQUESTS = 429;
    public static final int INTERNAL_SERVER_ERROR = 500;
    public static final int BAD_GATEWAY = 502;
}
