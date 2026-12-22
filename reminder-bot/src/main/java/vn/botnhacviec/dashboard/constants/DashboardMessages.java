package vn.botnhacviec.dashboard.constants;

/** Câu trả lời của DashboardService. Chỗ %s được điền bằng formatted(). */
public final class DashboardMessages {

    // user
    public static final String TAI_KHOAN_KHONG_CON_TON = "Tài khoản không còn tồn tại";

    // me
    public static final String BAN = "Bạn";

    // editReminder
    public static final String KHONG_TIM_THAY_NHAC_NAY = "Không tìm thấy nhắc này";

    // calendar
    public static final String KHOANG_NGAY_KHONG_HOP_LE = "Khoảng ngày không hợp lệ (tối đa 62 ngày)";
    public static final String CALENDAR_TEXT = "🔁 %s";
    public static final String CALENDAR_TEXT_2 = "📌 %s";

    // addNote
    public static final String NOI_DUNG_GHI_CHU_DANG = "Nội dung ghi chú đang trống";

    // deleteNote
    public static final String KHONG_TIM_THAY_GHI_CHU = "Không tìm thấy ghi chú này";

    // photo
    public static final String KHONG_TIM_THAY_ANH = "Không tìm thấy ảnh";
    public static final String ANH_KHONG_CON_TAI_DUOC = "Ảnh không còn tải được";

    // ask
    public static final String BAN_MUON_HOI_GI = "Bạn muốn hỏi gì?";
    public static final String MINH_KHONG_TRA_LOI_DUOC = "Mình không trả lời được câu này.";
    public static final String MINH_KHONG_THAY_GHI_CHU = "Mình không thấy ghi chú nào khớp. (Bật AI để hỏi bằng câu tự nhiên.)";

    // assign
    public static final String BAN_CHUA_GHI_NOI_DUNG = "Bạn chưa ghi nội dung việc";
    public static final String THOI_HAN_NAY_DA_QUA = "Thời hạn này đã qua";

    // changeTask
    public static final String DA_HUY = "🗑️ %s đã hủy #%s: %s";
    public static final String KHONG_TIM_THAY_VIEC_NAY = "Không tìm thấy việc này";
    public static final String CHI_NGUOI_DUOC_GIAO_VIEC = "Chỉ người được giao, người giao việc hoặc trưởng nhóm mới đánh dấu xong được";
    public static final String CHI_NGUOI_GIAO_VIEC_HOAC = "Chỉ người giao việc hoặc trưởng nhóm mới hủy được";
    public static final String VIEC_NAY_DA_DONG_ROI = "Việc này đã đóng rồi";

    // updateSettings
    public static final String GIO_YEN_LANG_CAN_DU = "Giờ yên lặng cần đủ giờ bắt đầu và kết thúc (khác nhau)";

    // membership
    public static final String BAN_KHONG_TRONG_NHOM_NAY = "Bạn không ở trong nhóm này";

    // parse
    public static final String BAN_CHUA_NHAP_NOI_DUNG = "Bạn chưa nhập nội dung";
    public static final String THOI_DIEM_NAY_DA_QUA = "Thời điểm này đã qua rồi";
    public static final String MINH_CHUA_THAY_THOI_GIAN = "Mình chưa thấy thời gian. Thử: \"mai 8h nộp bài\"";

    // time
    public static final String GIO_KHONG_HOP_LE = "Giờ không hợp lệ: %s";

    private DashboardMessages() {
    }
}
