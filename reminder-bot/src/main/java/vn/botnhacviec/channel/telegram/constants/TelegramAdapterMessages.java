package vn.botnhacviec.channel.telegram.constants;

/** Câu trả lời của TelegramAdapter. Chỗ %s được điền bằng formatted(). */
public final class TelegramAdapterMessages {

    // send
    public static final String BAM_SAO_CHEP_LIEN_KET = "Bấm Sao chép liên kết rồi dán vào thanh địa chỉ trình duyệt trên máy chạy bot.";
    public static final String BAM_MO_DASHBOARD_DE_DANG = "Bấm Mở dashboard để đăng nhập.";
    public static final String CHI_DUNG_MOT_LAN_TRONG = "🔐 %s\nChỉ dùng một lần trong 10 phút. Không chia sẻ liên kết.";

    // sendPhoto
    public static final String KHONG_CO_ANH_DE_GUI = "Không có ảnh để gửi";

    // keyboard
    public static final String SAO_CHEP_LIEN_KET = "📋 Sao chép liên kết";
    public static final String MO_DASHBOARD = "🖥️ Mở dashboard";

    private TelegramAdapterMessages() {
    }
}
