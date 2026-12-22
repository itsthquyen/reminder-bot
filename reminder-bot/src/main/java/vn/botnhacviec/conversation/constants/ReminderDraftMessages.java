package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ReminderDraftService. Chỗ %s được điền bằng formatted(). */
public final class ReminderDraftMessages {

    // preview
    public static final String NOI_DUNG_CAN_DAI_TU = "Nội dung cần dài từ 1 đến 500 ký tự. Chưa lưu.";
    public static final String GHI_CHU = "Ghi chú";
    public static final String LICH = "Lịch %s";
    public static final String GHI_CHU_2 = "ghi chú";
    public static final String LICH_2 = "lịch";
    public static final String CHUA_LUU_NHAN_XAC_HOAC = "%s · %s%s\nChưa lưu. Nhắn “xác nhận %s” hoặc “hủy” trong 5 phút.";

    // voice
    public static final String CHUA_CO_LENH_RO_RANG = "Chưa có lệnh rõ ràng. Hãy gửi lại bằng chữ.";
    public static final String CHUA_NHAN_RA_LENH_THU = 
            "Chưa nhận ra lệnh. Thử “nhắc mai 8 giờ đi họp”, “ghi chú mua sữa” hoặc “chi ăn sáng 35 nghìn”.";

    // auto
    public static final String DE_DAT_DUNG_GIO_NHAN = "Để đặt đúng giờ, nhắn “nhắc mai 15h đọc sách”. Tự xếp lịch chỉ cần ngày và nội dung.";
    public static final String KHONG_CON_KHOANG_TRONG_30 = "Không còn khoảng trống 30 phút từ 08:00 đến 21:00. Hãy thử ngày khác.";
    public static final String GIO_TRONG_NGAY_NHAN_XEP = "Giờ trống ngày %s · %s. Nhắn “xếp lịch mai đọc sách” để chọn giờ đầu tiên.";

    // freeTimes
    public static final String BUOI_SANG = " buổi sáng";
    public static final String BUOI_TRUA = " buổi trưa";
    public static final String BUOI_CHIEU = " buổi chiều";
    public static final String BUOI_TOI = " buổi tối";
    public static final String BAN_KHONG_CON_KHOANG_TRONG = "Bạn không còn khoảng trống 30 phút trong %s.";
    public static final String GIO_TRONG_DAT_LICH_NHAC = "Giờ trống %s · %s\nĐặt lịch: “nhắc mình %s %s đọc sách”.";

    // conflict
    public static final String CO_THE_DOI_LICH_NAY = " Có thể đổi lịch này sang %s.";
    public static final String CO_LICH_KHAC_CACH_DUOI = "\n⚠️ Có lịch khác cách dưới 30 phút.%s";

    private ReminderDraftMessages() {
    }
}
