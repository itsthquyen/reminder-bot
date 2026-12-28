package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ReminderFollowUpResolver. Chỗ %s được điền bằng formatted(). */
public final class ReminderFollowUpResolverMessages {

    // shared
    public static final String OK_OKE_OKIE_UH_VANG = 
            "ok oke okie ừ uh vâng dạ rồi mình tôi vừa mới đánh dấu đã cho hết xong xuôi làm hoàn thành done lâu đó nhé nha đấy à uống gọi tắt ăn đi tưới nộp mua việc này";

    // fired
    public static final String FIRED_TEXT = "👍";
    public static final String LAN_TOI = "\n🔁 Lần tới: %s";
    public static final String DA_DANH_DAU_XONG = "✅ Đã đánh dấu xong: %s%s";
    public static final String NHAC_TIEP_SAU_HOAN_DOI = 
            "trong nhắc tiếp sau hoãn đợi chờ snooze khoan từ lát chưa làm bận đang xong tẹo giờ nay cùng vào lúc báo gọi kêu nhở";
    public static final String NHAC = "nhắc %s";
    public static final String GIO_NAY_DA_QUA_ROI = "Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.";
    public static final String SE_NHAC_LAI = "⏰ Sẽ nhắc lại: %s\n%s";
    public static final String CHUA_XONG_BAO_LAU_NUA = "“%s” chưa xong à? Bao lâu nữa mình nhắc lại?";
    public static final String FIRED_TEXT_10_PHUT_NUA = "10 phút nữa";
    public static final String FIRED_TEXT_10_PHUT_NUA_NHAC_LAI = "10 phút nữa nhắc lại";
    public static final String FIRED_TEXT_1_TIENG_NUA = "1 tiếng nữa";
    public static final String FIRED_TEXT_1_TIENG_NUA_NHAC_LAI = "1 tiếng nữa nhắc lại";
    public static final String MAI_CUNG_GIO = "Mai, cùng giờ";
    public static final String MAI_NHAC_LAI = "mai nhắc lại";

    // which
    public static final String MINH_VUA_NHAC_VIEC_BAN = "Mình vừa nhắc %s việc. Bạn đang nói việc nào?";
    public static final String LICH = "lịch #%s: %s";

    // reminder
    public static final String BAN_MUON_HUY_LICH_NAO = "Bạn muốn hủy lịch nào?";
    public static final String HUY_CAI_SO = "hủy cái số %s";
    public static final String NHAC_BAO_TRUOC_SOM_GIO = "nhắc báo trước sớm giờ khoảng nhớ thêm đặt";
    public static final String NO_HANG_MOI_THEO_NGAY = 
            "nó hàng mỗi hằng theo ngày tuần tháng nào cũng hôm đều nhắc lặp chạy một 1 lần lịch cố định kỳ như cứ daily";
    public static final String AY_THE_MAY_GIO_HOM = 
            "ấy thế mấy giờ hôm nào đặt gì đấy lịch lúc rồi xem lại nhắc đọc chưa đã được lưu khi ngày bữa việc mai";
    public static final String REMINDER_TEXT = "\n🔁 %s";
    public static final String DA_DAT_ROI_TOI_GIO = "📅 %s · %s%s\nĐã đặt rồi, tới giờ mình nhắc bạn.";
    public static final String MAY_GIO_KHI_NAO_LUC = "mấy giờ khi nào lúc hôm ngày ấy thế bữa";
    public static final String REMINDER_TEXT_2 = "📅 %s · %s";
    public static final String DUOC_KHONG = "được không";
    public static final String KHONG_PHAI = "không phải";
    public static final String CUNG_VAY_THE_NHU_CA = "cũng vậy thế y như cả thêm nhắc giờ đó chang copy lịch lúc";
    public static final String BAN_MUON_DOI_LICH_NAO = "Bạn muốn đổi lịch nào sang %s?";
    public static final String DOI_CAI_SO_SANG = "dời cái số %s sang %s";

    // drop
    public static final String LUC = "“%s” lúc %s. %s";

    // weekdays
    public static final String MAI_NAY_HOM_BUA_NGAY = "mai nay hôm bữa ngày nghỉ khỏi trừ bỏ nhắc không cần ra tạm một 1 đừng";
    public static final String RIENG_CHI_NHAC_LUC_VAO = "riêng chỉ nhắc lúc vào hàng tuần";

    /** Quanh giờ mới chỉ còn chừng này chữ lạ thì cả câu là lời dời lịch. */
    public static final int FEW_WORDS = 8;

    private ReminderFollowUpResolverMessages() {
    }
}
