package vn.botnhacviec.reminder.constants;

/** Câu trả lời của ReminderDeliveryService. Chỗ %s được điền bằng formatted(). */
public final class ReminderDeliveryMessages {

    // deliver
    public static final String AMOUNT_IN_DONG = "%,d đ";
    public static final String HIEN_CON_NO_DANH_DAU = "%s\nHiện còn nợ %s %s. Đánh dấu xong chỉ đóng lời nhắc.";
    public static final String CO_LOI_NHAC_DEN_GIO = "🔒 Có lời nhắc đến giờ. Mở /dangnhap để xem.";
    public static final String OI = "📌 %s ơi!\n%s";
    public static final String GUI_TRONG_NHOM = "gửi trong nhóm";
    public static final String KHONG_CO_KENH_NAO_NHAN = "Không có kênh nào nhắn được";
    public static final String SENT_BY_BROWSER = "gửi bằng thông báo trình duyệt";


    private ReminderDeliveryMessages() {
    }
}
