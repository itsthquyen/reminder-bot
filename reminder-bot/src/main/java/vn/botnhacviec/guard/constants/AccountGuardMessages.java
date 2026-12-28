package vn.botnhacviec.guard.constants;

/** Câu trả lời của AccountGuardService. Chỗ %s được điền bằng formatted(). */
public final class AccountGuardMessages {

    // setup
    public static final String KIEM_TRA_GIOI_HAN_TIN = "Kiểm tra giới hạn tin nhắn và ảnh";

    // backfill
    public static final String KHONG_DOC_DUOC_KHO_ANH = "Không đọc được kho ảnh";

    // verify
    public static final String HAY_DAT_PIN_TRUOC = "Hãy đặt PIN trước.";
    public static final String PIN_TAM_KHOA_THU_LAI = "PIN tạm khóa. Thử lại sau 15 phút.";
    public static final String PIN_TAM_KHOA_15_PHUT = "PIN tạm khóa 15 phút.";
    public static final String PIN_KHONG_DUNG = "PIN không đúng.";

    // setPin
    public static final String PIN_CAN_6_12_CHU = "PIN cần 6–12 chữ số.";

    // unlockChat
    public static final String HAY_MO_CHAT_RIENG_VOI = "Hãy mở chat riêng với bot trên kênh này trước.";

    // suspend
    public static final String KHONG_DUOC_DOI_TRANG_THAI = "Không được đổi trạng thái tài khoản này.";
    public static final String KHONG_TIM_THAY_NGUOI_DUNG = "Không tìm thấy người dùng.";

    public static final String CAN_QUYEN_QUAN_TRI_VA = "Cần quyền quản trị và PIN.";

    private AccountGuardMessages() {
    }
}
