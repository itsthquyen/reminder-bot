package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ChoicePromptService. Chỗ %s được điền bằng formatted(). */
public final class ChoicePromptMessages {

    // ask
    public static final String BAM_CHON_HOAC_NHAN_SO = "%s\nBấm chọn, hoặc nhắn số từ 1 đến %s.";

    // askTime
    public static final String BAN_MUON_MINH_NHAC_LUC = 
            "Bạn muốn mình nhắc “%s” lúc nào? Trả lời ngày giờ, ví dụ “mai 8h” hoặc “30 phút nữa”. Chưa đặt lịch.";
    public static final String ASK_TIME_TEXT_30_PHUT_NUA = "30 phút nữa";
    public static final String NHAC_TOI_30_PHUT_NUA = "nhắc tôi 30 phút nữa %s";
    public static final String SANG_MAI_08_00 = "Sáng mai 08:00";
    public static final String NHAC_TOI_SANG_MAI = "nhắc tôi 8h sáng mai %s";
    public static final String TOI_NAY_20_00 = "Tối nay 20:00";
    public static final String NHAC_TOI_HOM_NAY = "nhắc tôi 20h hôm nay %s";
    public static final String TOI_MAI_20_00 = "Tối mai 20:00";
    public static final String NHAC_TOI_MAI = "nhắc tôi 20h mai %s";

    // unsure
    public static final String MINH_KHONG_THAY_BAN_LUU = "🤔 Mình không thấy bạn lưu thông tin này. Bạn muốn xem gì?";
    public static final String LICH_SAP_TOI = "📅 Lịch sắp tới";
    public static final String CHI_TIEU_HOM_NAY = "💰 Chi tiêu hôm nay";
    public static final String TONG_CHI_HOM_NAY = "tổng chi hôm nay";
    public static final String GHI_CHU_DA_LUU = "📝 Ghi chú đã lưu";
    public static final String MINH_CHUA_THAY_THOI_GIAN = "🤔 Mình chưa thấy thời gian trong câu này nên chưa làm gì. Bạn muốn làm gì với “%s”?";
    public static final String NHAC_MINH_VIEC_NAY = "⏰ Nhắc mình việc này";
    public static final String NHAC_TOI = "nhắc tôi %s";
    public static final String LUU_THANH_GHI_CHU = "📝 Lưu thành ghi chú";
    public static final String TIM_TRONG_GHI_CHU = "🔎 Tìm trong ghi chú";

    // choices
    public static final String DAY_LA_TIEN_VAO_HAY = "Đây là tiền vào hay tiền ra";
    public static final String CHI = "💸 Chi %s%s";
    public static final String THU = "💰 Thu %s%s";
    public static final String MUON_MINH = "%s mượn mình %s";
    public static final String MUON_TOI = "%s mượn tôi %s";
    public static final String MINH_MUON = "Mình mượn %s %s";
    public static final String TOI_NO = "tôi nợ %s %s";
    public static final String SUA_THANH = "✏️ Sửa “%s” thành %s";
    public static final String SUA_KHOAN = "sửa khoản #%s %sđ";
    public static final String BAN_MUON_SUA_THANH_HAY = "Bạn muốn sửa “%s” thành %s, hay ghi khoản mới? %s";
    public static final String SO_TIEN_CHUA_CO_DON = "Số tiền chưa có đơn vị";

    // propose
    public static final String MINH_CHUA_DAT_LICH_MUON = 
            "Mình chưa đặt lịch. Muốn được nhắc, bạn nhắn “nhắc tôi mai 8h họp”. Muốn lưu thông tin, bạn nhắn “ghi: …”.";
    public static final String LUC = "lúc %s";
    public static final String NHAC_TRUOC = ", nhắc trước %s";
    public static final String MINH_CHUA_DAT_LICH_NHAC = 
            "Mình chưa đặt lịch. Nhắc bạn “%s” %s%s nhé? Nhắn “ừ” để đặt. Nếu chỉ muốn lưu lại, nhắn “ghi: …”.";

    private ChoicePromptMessages() {
    }
}
