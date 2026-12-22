package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ChatCommandService. Chỗ %s được điền bằng formatted(). */
public final class ChatCommandMessages {

    // handleCommand
    public static final String MA_CUA_BAN_LA = "Mã %s của bạn là %s";
    public static final String QUYEN_RIENG_TU_XUAT_VA = "Quyền riêng tư, xuất và xóa dữ liệu: %sprivacy.html";
    public static final String KHONG_GUI_PIN_VAO_CHAT = "Không gửi PIN vào chat. Nhắn /dangnhap rồi vào Cài đặt → Bảo mật để đặt PIN hoặc mở chat.";
    public static final String DA_KHOA_CAC_PHIEN_VA = "Đã khóa các phiên và chat riêng.";
    public static final String BAN_CHUA_CO_PIN_XEM = "Bạn chưa có PIN. Xem /pin.";
    public static final String GO_TIM_TU_KHOA_VI = "Gõ /tim <từ khóa>, ví dụ: /tim wifi";
    public static final String KHONG_TIM_THAY_GHI_CHU = "🔎 Không tìm thấy ghi chú nào có \"%s\".";
    public static final String GO_HOI_CAU_VI_DU = "Gõ /hoi <câu hỏi>, ví dụ: /hoi mật khẩu wifi nhà Nam là gì";
    public static final String MINH_KHONG_THAY_BAN_LUU = "🤔 Mình không thấy bạn lưu thông tin này.";
    public static final String MINH_KHONG_BIET_LENH_GO = "Mình không biết lệnh /%s. Gõ /help để xem các lệnh nhé.";

    // link
    public static final String MA_LIEN_KET_CUA_BAN = 
            "🔗 Mã liên kết của bạn: %s (hết hạn sau 10 phút)\n"
                    + "Mở bot trên nền tảng còn lại (Zalo/Telegram) và nhắn: /lienket %s";
    public static final String DA_LIEN_KET_TAI_KHOAN = 
            "✅ Đã liên kết tài khoản! Nhắc việc và việc nhóm của bạn giờ dùng chung "
                    + "trên các nền tảng. Gõ /list để xem.";
    public static final String HAI_TAI_KHOAN_NAY_DA = "Hai tài khoản này đã là một rồi 👍";
    public static final String MA_KHONG_DUNG_HOAC_DA = "❌ Mã không đúng hoặc đã hết hạn. Tạo mã mới bằng /lienket ở nền tảng kia.";

    private ChatCommandMessages() {
    }
}
