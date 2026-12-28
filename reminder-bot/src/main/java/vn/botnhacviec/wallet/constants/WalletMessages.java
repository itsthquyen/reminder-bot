package vn.botnhacviec.wallet.constants;

/** Câu trả lời của WalletService. Chỗ %s được điền bằng formatted(). */
public final class WalletMessages {

    // require
    public static final String VI_KHONG_TON_TAI_HOAC = "Ví không tồn tại hoặc đã lưu trữ.";

    // named
    public static final String CHUA_RO_VI_NHAN_DANH = "Chưa rõ ví “%s”. Nhắn “danh sách ví” rồi chọn đúng tên hoặc #mã.";

    // cleanName
    public static final String TEN_VI_CAN_1_40 = "Tên ví cần 1–40 ký tự, bắt đầu bằng chữ. Không dùng số tài khoản.";
    public static final String MOI_TAI_KHOAN_TOI_DA = "Mỗi tài khoản tối đa 50 ví.";
    public static final String DA_CO_VI_TRUNG_TEN = "Đã có ví trùng tên. Hãy chọn tên khác.";

    // show
    public static final String CHUA_CO_VI_NHAN_TAO = "Chưa có ví. Nhắn “tạo ví Tiền mặt 2tr” hoặc “tạo ví Ngân hàng”.";
    public static final String VI_CUA_BAN = "Ví của bạn";
    public static final String MAC_DINH = " (mặc định)";
    public static final String LUU_TRU = " (lưu trữ)";
    public static final String TONG_CAC_VI_CHUA_GOM = "%s\nTổng các ví %s\nChưa gồm giao dịch không gắn ví.";

    // archive
    public static final String CHI_LUU_TRU_VI_DA = "Chỉ lưu trữ ví đã về 0 và không phải ví mặc định.";

    // transfer
    public static final String PHI_CHUYEN_VI = "Phí chuyển ví";

    // nameOf
    public static final String CHUA_GAN_VI = "Chưa gắn ví";

    private WalletMessages() {
    }
}
