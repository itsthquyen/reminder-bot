package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ReminderCommandService. Chỗ %s được điền bằng formatted(). */
public final class ReminderCommandMessages {

    // answerSchedule
    public static final String LICH_NHAC_NGAY = "📅 Lịch nhắc ngày %s";
    public static final String CHUA_CO_LOI_NHAC_NAO = "%s\nChưa có lời nhắc nào.";

    // createReminder
    public static final String MINH_CHUA_CHAC_PHAN_NEN = 
            "Mình chưa chắc phần “%s” nên chưa đặt lịch. Bạn viết rõ ngày giờ giúp mình, ví dụ “nhắc mình 20/12 7h30 đi khám”.";

    // delete
    public static final String GO_XOA_KEM_SO_THU = "Gõ /xoa kèm số thứ tự trong /list, ví dụ: /xoa 2 (xóa nhiều: /xoa 1 3)";

    // edit
    public static final String GO_SUA_SO_THU_TU = "Gõ /sua <số thứ tự> <thời gian mới>, ví dụ: /sua 2 9h hoặc /sua 2 thứ 6 14h nộp báo cáo";
    public static final String KHONG_CO_VIEC_SO_XEM = "Không có việc số %s. Xem số thứ tự bằng /list";
    public static final String DA_SUA = "✏️ Đã sửa: %s\n⏰ %s%s";

    // completeTask
    public static final String GO_XONG_SO_VIEC_VD = "Gõ /xong <số việc>, vd /xong 12. Xem số việc bằng /cuatoi";
    public static final String DA_XONG_MINH_BAO_CHO = "✅ Đã xong #%s: %s. Mình đã báo cho nhóm!";
    public static final String KHONG_CO_VIEC_XEM_BANG = "Không có việc #%s. Xem bằng /cuatoi";
    public static final String VIEC_KHONG_PHAI_CUA_BAN = "Việc #%s không phải của bạn.";
    public static final String VIEC_DA_DONG_ROI = "Việc #%s đã đóng rồi.";

    private ReminderCommandMessages() {
    }
}
