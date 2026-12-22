package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ReminderPhraseTranslator. Chỗ %s được điền bằng formatted(). */
public final class ReminderPhraseTranslatorMessages {

    // target
    public static final String KHONG_CO_LICH_SO_XEM = "Không có lịch số %s. Xem lại bằng /list. Chưa đổi gì.";
    public static final String CO_LICH_GIONG_BAN_NOI = "Có %s lịch giống “%s”:\n%s\nBạn nói rõ thêm nhé, hoặc dùng số trong /list. Chưa đổi gì.";
    public static final String BAN_MUON_DOI_LICH_NAO = "Bạn muốn đổi lịch nào?\n%s\nVí dụ “dời cái số 1 sang 9h”. Chưa đổi gì.";

    // changed
    public static final String GIO_NAY_DA_QUA_ROI = "Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.";
    public static final String LICH_NAY_KHONG_CON_CHO = "Lịch này không còn chờ nhắc. Xem lại bằng /list.";
    public static final String LAP_LAI = "\n🔁 Lặp lại %s";
    public static final String NHAC_TRUOC = "\n🔔 Nhắc trước %s";
    public static final String DA_SUA_LICH = "✏️ Đã sửa lịch %s\n⏰ %s%s%s%s";

    // reminderEdits
    public static final String NHAC_HANG_TUAN = "nhắc %s hàng tuần";
    public static final String NHAC = "nhắc %s";
    public static final String MINH_DOI_TUNG_LICH_MOT = 
            "Mình đổi từng lịch một để tránh nhầm. Bạn nói tên lịch, ví dụ “dời họp sang thứ 6”. Chưa đổi gì.";
    public static final String LUC = "“%s” lúc %s. %s";

    // split
    public static final String LICH_KHONG_LAP_VAO_CUNG = "Lịch “%s” không lặp vào %s cùng các thứ khác nên chưa đổi gì. Xem lại bằng /list.";
    public static final String CHUA_DOI_GI = "%s Chưa đổi gì.";
    public static final String DA_DOI_RIENG_CUA_SANG = "✏️ Đã đổi riêng %s của “%s” sang %s.\nCác ngày %s vẫn %s.";

    // moveTo
    public static final String THU_2_TUAN_SAU = "thứ 2 tuần sau";
    public static final String THU = "thứ ";
    public static final String CHU_NHAT = "chủ nhật";
    public static final String NGAY = "ngày";
    public static final String HOM = "hôm";
    public static final String GIO = "giờ";
    public static final String RUOI = "rưỡi";
    public static final String TUAN = "tuần";
    public static final String CUOI = "cuối";
    public static final String TOI = "tối";
    public static final String CHIEU = "chiều";
    public static final String SANG = "sáng";
    public static final String TRUA = "trưa";
    public static final String THANG = "tháng";
    public static final String NGAY_MAI = "ngày mai";
    public static final String DAY_LA_LICH_LAP_LAI = 
            "Đây là lịch lặp lại. Để đổi riêng một lần, nhắn “riêng mai 9h”. Để đổi cả chuỗi, chỉ gửi giờ mới. Chưa đổi gì.";

    // reminderCreation
    public static final String BAO_THUC = " báo thức";
    public static final String NHAC_TOI = "nhắc tôi %s%s";
    public static final String HET_GIO = " hết giờ";
    public static final String NHAC_TOI_NUA = "nhắc tôi %s %s nữa%s";
    public static final String NHAC_TOI_2 = "nhắc tôi %s";
    public static final String NHAC_TOI_DAY = "nhắc tôi %s dậy";
    public static final String DANH_THUC = "đánh thức";
    public static final String DAY = "dậy ";
    public static final String DAY_2 = "%s dậy";

    private ReminderPhraseTranslatorMessages() {
    }
}
