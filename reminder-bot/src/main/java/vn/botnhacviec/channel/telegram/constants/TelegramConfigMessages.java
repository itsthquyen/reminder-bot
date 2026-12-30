package vn.botnhacviec.channel.telegram.constants;

/** Câu trả lời của TelegramConfig. Chỗ %s được điền bằng formatted(). */
public final class TelegramConfigMessages {

    // shared
    public static final String BANG_NUT_BAM_NHANH = "Bảng nút bấm nhanh";
    public static final String KE_HOACH = "Lịch, việc, tiền, nhà và nhóm bằng nút bấm";
    public static final String XEM_VIEC_SAP_TOI = "Xem việc sắp tới";
    public static final String XOA_NHAC_VD_2 = "Xóa nhắc, vd: /xoa 2";
    public static final String DOI_GIO_VD_SUA_2 = "Đổi giờ, vd: /sua 2 9h";
    public static final String XEM_GHI_CHU_DA_LUU = "Xem ghi chú đã lưu";
    public static final String DAY_BOT_CACH_NOI_RIENG = "Dạy bot cách nói riêng";
    public static final String BAO_MAT_TAI_KHOAN_BANG = "Bảo mật tài khoản bằng PIN trên web";
    public static final String KHOA_CHAT_VA_PHIEN_WEB = "Khóa chat và phiên web";
    public static final String CHINH_SACH_RIENG_TU_VA = "Chính sách riêng tư và hướng dẫn xóa dữ liệu";
    public static final String BO_NHO_DU_AN_HOA = "Bộ nhớ, dự án, hóa đơn, tiết kiệm và thói quen";
    public static final String GHI_THU_CHI_VA_XEM = "Ghi thu chi và xem tổng theo ngày, tháng hoặc chuyến";
    public static final String THU_MOT_CAU_MA_KHONG = "Thử một câu mà không tạo dữ liệu";
    public static final String XEM_CAC_MAU_DA_HOC = "Xem các mẫu đã học";
    public static final String QUEN_MOT_MAU_DA_HOC = "Quên một mẫu đã học";
    public static final String TIM_GHI_CHU_VD_WIFI = "Tìm ghi chú, vd: /tim wifi";
    public static final String HOI_TRO_LY_VD_PASS = "Hỏi trợ lý, vd: /hoi pass wifi nhà Nam";
    public static final String MO_DASHBOARD_TREN_WEB = "Mở dashboard trên web";
    public static final String BAT_TAT_VIEC_TU_LAM = "Bật tắt những việc bot tự làm";
    public static final String XEM_CAI_DAT = "Xem cài đặt";
    public static final String GIO_TOM_TAT_BUOI_SANG = "Giờ tóm tắt buổi sáng, vd: /tomtat 07:00";
    public static final String GIO_KHONG_LAM_PHIEN_VD = "Giờ không làm phiền, vd: /yenlang 23:00-06:00";
    public static final String HUONG_DAN_CACH_NHAN = "Hướng dẫn cách nhắn";

    // setup
    public static final String TELEGRAM_MODE_WEBHOOK_CAN_SECRET = 
            "TELEGRAM_MODE=webhook cần TELEGRAM_WEBHOOK_SECRET dài 16-256 ký tự "
                        + "(chỉ gồm A-Z, a-z, 0-9, _ và -)";
    public static final String TELEGRAM_MODE_WEBHOOK_CAN_APP = "TELEGRAM_MODE=webhook cần APP_BASE_URL bắt đầu bằng https://";

    // onReady
    public static final String MO_APP = "📱 Mở app";

    // matches
    public static final String CHUA_CO_TELEGRAM_BOT_TOKEN = "⚠️ Chưa có TELEGRAM_BOT_TOKEN → bot Telegram chưa chạy. Xem README mục 'Chạy trên máy'.";

    private TelegramConfigMessages() {
    }
}
