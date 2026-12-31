package vn.botnhacviec.messaging.constants;

/** Câu trả lời của ReplyBuilder. Chỗ %s được điền bằng formatted(). */
public final class ReplyBuilderMessages {

    // welcome
    public static final String CHAO_BAN = "Chào bạn!";
    public static final String CHAO = "Chào %s!";

    // start
    public static final String GREETING_WITH_EXAMPLES = "%s 👋\n\nMình là bot nhắc việc. Bạn cứ nhắn như nói chuyện, ví dụ “mai 8h nộp bài” hoặc “ăn trưa 50k”.\n"
            + "Mình cũng tự gửi tin nóng, tổng kết và nhắc ghi sổ nếu bạn bật: nhắn “tự động”.";
    public static final String TRY_OUT = "👇 Thử ngay một lời nhắc thật, không thích thì bấm Hủy:";
    public static final String TRY_SOON = "⏰ 10 phút nữa uống nước";
    public static final String TRY_SOON_SENTENCE = "nhắc tôi 10 phút nữa uống nước";
    public static final String TRY_TOMORROW = "🌅 8h sáng mai tập thể dục";
    public static final String TRY_TOMORROW_SENTENCE = "nhắc tôi 8h sáng mai tập thể dục";
    public static final String KE_HOACH = "📅 Kế hoạch";

    // shared
    public static final String TONG_CHI_HOM_NAY = "tổng chi hôm nay";
    public static final String THU_CHI_THANG_NAY = "thu chi tháng này";
    public static final String SO_NO = "sổ nợ";
    public static final String VIEC_SAP_TOI = "📋 Việc sắp tới";
    public static final String GHI_CHU = "🗂️ Ghi chú";
    public static final String CHI_HOM_NAY = "💸 Chi hôm nay";
    public static final String THU_CHI_THANG_NAY_2 = "📊 Thu chi tháng này";
    public static final String SO_NO_2 = "🧾 Sổ nợ";
    public static final String CAI_DAT = "⚙️ Cài đặt";
    public static final String MO_WEB = "🌐 Mở web";
    public static final String HUONG_DAN = "❓ Hướng dẫn";

    // menu
    public static final String BAM_DE_CHON_NHANH = "👇 Bấm để chọn nhanh:";

    // noTime
    public static final String MINH_CHUA_THAY_THOI_GIAN = 
            "🤔 Mình chưa thấy thời gian trong câu này.\n"
                + "Bạn muốn đặt lịch, lưu hay tìm? Thử “nhắc tôi mai 8h nộp bài”, “lưu lại mã cửa 1234” hoặc “tìm mã cửa” nhé.\n"
                + "Bạn cũng có thể dạy mình bằng “học: câu bạn hay nói = câu mình hiểu” hoặc xem /hoc.";

    // invalidTime
    public static final String CHUA_DAT_LICH_KIEM_TRA = 
            "Chưa đặt lịch. Kiểm tra lại ngày, giờ và chu kỳ lặp. Ví dụ “nhắc tôi mỗi ngày 8h và 20h đọc sách”.";

    // past
    public static final String THOI_DIEM_NAY_DA_QUA = "⌛ Thời điểm này đã qua rồi. Bạn kiểm tra lại ngày giờ nhé.";

    // limit
    public static final String XOA_BOT_NHAC_CU_BANG = "🔒 %s\nXóa bớt nhắc cũ bằng /list và /xoa, hoặc nâng cấp gói Pro (sắp có).";

    // settings
    public static final String TAT_BAT_TOMTAT_07_00 = "tắt (bật: /tomtat 07:00)";
    public static final String DOI_TOMTAT_06_30_TAT = "%s (đổi: /tomtat 06:30 · tắt: /tomtat tat)";
    public static final String BAN_TIN_CA_NHAN_VA = "bản tin cá nhân %s và %s (/bantin tat để tắt)";
    public static final String TAT_BAT_YENLANG_23_00 = "tắt (bật: /yenlang 23:00-06:00)";
    public static final String TAT_YENLANG = "%s–%s (tắt: /yenlang tat)";
    public static final String MIEN_PHI = "Miễn phí";
    public static final String CAI_DAT_CUA_BAN_MUI = 
            "⚙️ Cài đặt của bạn\n"
                + "• Múi giờ: %s\n"
                + "• Tóm tắt buổi sáng: %s\n"
                + "• Giờ yên lặng: %s\n"
                + "• Gói: %s";

    // groupNotSupported
    public static final String CHE_DO_NHOM_SE_CO = "👥 Chế độ nhóm sẽ có ở bản sau. Hiện tại bạn nhắn riêng cho mình nhé!";

    private ReplyBuilderMessages() {
    }
}
