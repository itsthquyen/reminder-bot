package vn.botnhacviec.account.constants;

/** Câu trả lời của AuthController. Chỗ %s được điền bằng formatted(). */
public final class AuthApiMessages {

    // login
    public static final String LINK_DANG_NHAP_KHONG_DUNG = 
            "Link đăng nhập không đúng, đã dùng hoặc đã hết hạn. Nhắn /dangnhap cho bot để lấy link mới.";

    // telegram
    public static final String KHONG_XAC_THUC_DUOC_TU = "Không xác thực được từ Telegram";

    // AuthInterceptor
    public static final String SESSION_EXPIRED_JSON = "{\"error\":\"Chưa đăng nhập hoặc phiên đã hết hạn\"}";
    public static final String ACCOUNT_SUSPENDED = "Tài khoản đã bị khóa.";
    public static final String TOO_MANY_REQUESTS = "Quá nhiều yêu cầu. Hãy thử lại sau một phút.";
    public static final String UNLOCK_WITH_PIN = "Hãy mở khóa bằng PIN.";

    private AuthApiMessages() {
    }
}
