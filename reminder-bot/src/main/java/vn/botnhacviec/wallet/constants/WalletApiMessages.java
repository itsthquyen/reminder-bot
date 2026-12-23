package vn.botnhacviec.wallet.constants;

/** Câu trả lời của WalletController. Chỗ %s được điền bằng formatted(). */
public final class WalletApiMessages {

    // today
    public static final String KHONG_TIM_THAY_TAI_KHOAN = "Không tìm thấy tài khoản";

    // preview
    public static final String NHAP_TOI_DA_KY_TU = "Nhập tối đa 1500 ký tự.";
    public static final String CHUA_GHI = "Chưa ghi. %s";
    public static final String CAN_TEN_TUNG_NGUOI_VA = "Cần tên từng người và số tiền.";

    // confirm
    public static final String BAN_XEM_TRUOC_KHONG_CON = "Bản xem trước không còn hiệu lực.";
    public static final String DA = "Đã ";

    private WalletApiMessages() {
    }
}
