package vn.botnhacviec.account.constants;

/** Câu trả lời của AuthController. Chỗ %s được điền bằng formatted(). */
public final class AuthApiMessages {

    // login
    public static final String LINK_DANG_NHAP_KHONG_DUNG = 
            "Link đăng nhập không đúng, đã dùng hoặc đã hết hạn. Nhắn /dangnhap cho bot để lấy link mới.";

    // telegram
    public static final String KHONG_XAC_THUC_DUOC_TU = "Không xác thực được từ Telegram";

    private AuthApiMessages() {
    }
}
