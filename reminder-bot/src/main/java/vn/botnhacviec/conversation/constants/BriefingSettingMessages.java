package vn.botnhacviec.conversation.constants;

/** Câu trả lời của BriefingSettingService. Chỗ %s được điền bằng formatted(). */
public final class BriefingSettingMessages {

    // briefing
    public static final String DA_TAT_BAN_TIN_CA = "Đã tắt bản tin cá nhân. Áp dụng lại cài đặt /tomtat.";
    public static final String DA_BAT_BAN_TIN_CA = "Đã bật bản tin cá nhân lúc %s và %s thay cho /tomtat. Tắt bằng /bantin tat.";
    public static final String DANG_TAT = "đang tắt";
    public static final String VA = "%s và %s";
    public static final String BAN_TIN_CA_NHAN_DUNG = "Bản tin cá nhân %s. Dùng /bantin 07:00 21:00 (sáng trước 12h, tối từ 12h) hoặc /bantin tat.";

    // digest
    public static final String BAN_DANG_DUNG_TIN_CA = "Bạn đang dùng bản tin cá nhân. Gõ /bantin để xem giờ hoặc /bantin tat để dùng lại /tomtat.";
    public static final String DA_TAT_TOM_BUOI_SANG = "🔕 Đã tắt tóm tắt buổi sáng.";
    public static final String GO_TOMTAT_KEM_GIO_VI = "Gõ /tomtat kèm giờ, ví dụ: /tomtat 06:30 — hoặc /tomtat tat để tắt.";
    public static final String MOI_SANG_LUC_MINH_SE = "☀️ Mỗi sáng lúc %s mình sẽ gửi việc trong ngày, thời tiết, tin nóng, giá vàng và chứng khoán.";

    // quiet
    public static final String DA_TAT_GIO_YEN_LANG = "🔔 Đã tắt giờ yên lặng.";
    public static final String GO_YENLANG_TU_DEN_VI = "Gõ /yenlang <từ>-<đến>, ví dụ: /yenlang 23:00-06:00 — hoặc /yenlang tat để tắt.";
    public static final String TU_DEN_MINH_SE_KHONG = "🌙 Từ %s đến %s mình sẽ không nhắc; nhắc rơi vào giờ này sẽ được dời tới %s.";

    // isOff
    public static final String TAT = "tắt";

    private BriefingSettingMessages() {
    }
}
