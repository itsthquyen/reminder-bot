package vn.botnhacviec.account.constants;

/** Câu trả lời của PasswordService. Chỗ %s được điền bằng formatted(). */
public final class PasswordMessages {

    // name
    public static final String TEN_DANG_NHAP_CAN_3 = 
            "Tên đăng nhập cần 3–40 ký tự, bắt đầu bằng chữ hoặc số, chỉ dùng a–z, 0–9, dấu chấm, gạch ngang và gạch dưới.";

    // store
    public static final String DUNG_MAT_KHAU_12_KY = "Dùng mật khẩu 12–256 ký tự khác tên đăng nhập.";
    public static final String TEN_DANG_NHAP_DA_DUOC = "Tên đăng nhập đã được dùng. Hãy chọn tên khác.";

    // limit
    public static final String BAN_THU_QUA_NHIEU_LAN = "Bạn thử quá nhiều lần. Vui lòng đợi một phút.";

    // login
    public static final String TEN_DANG_NHAP_HOAC_MAT = "Tên đăng nhập hoặc mật khẩu không đúng.";
    public static final String TAI_KHOAN_KHONG_KHA_DUNG = "Tài khoản không khả dụng.";

    // configure
    public static final String MAT_KHAU_HIEN_TAI_KHONG = "Mật khẩu hiện tại không đúng.";

    private PasswordMessages() {
    }
}
