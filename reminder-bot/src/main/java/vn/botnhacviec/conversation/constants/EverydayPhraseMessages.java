package vn.botnhacviec.conversation.constants;

/** Câu trả lời của EverydayPhraseService. Chỗ %s được điền bằng formatted(). */
public final class EverydayPhraseMessages {

    // pick
    public static final String KHONG_CO_LUA_CHON_BAN = "Không có lựa chọn %s. Bạn chọn từ 1 đến %s nhé, hoặc nhắn “thôi”.";
    public static final String DUOC_MINH_BO_QUA_CHUA = "Được, mình bỏ qua, chưa ghi hay đặt gì cả.";
    public static final String CHI = "💸 Chi";
    public static final String THU = "💰 Thu";

    // early
    public static final String NHAC = "nhắc %s";
    public static final String DUOC_MINH_KHONG_DAT_LICH = "Được, mình không đặt lịch này.";
    public static final String GIO_NAY_DA_QUA_ROI = "Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đặt lịch.";

    // teaching
    public static final String DE_DAY_MINH_CACH_NOI = 
            "Để dạy mình cách nói này, bạn gửi: “học: %s = %s”. Mình sẽ cho xem trước rồi mới lưu. Chưa ghi gì.";

    // clockQuestion
    public static final String GIO_VIET_NAM = " giờ Việt Nam.";
    public static final String BAY_GIO_LA = "Bây giờ là %s%s";
    public static final String MINH_CHUA_BIET_GIO_NOI = "Mình chưa biết giờ ở nơi này. Ở Việt Nam đang là %s.";
    public static final String DO_DANG_LA = "Ở đó đang là %s, %s %s.";
    public static final String MUNG = "mùng ";
    public static final String NGAY = "ngày ";
    public static final String GIENG = "Giêng";
    public static final String CHAP = "Chạp";
    public static final String NHUAN = " nhuận";
    public static final String HOM_NAY_LA_THANG_AM = "Hôm nay %s là %s%s tháng %s%s âm lịch.";
    public static final String HOM_NAY_LA = "Hôm nay là %s, %s.";
    public static final String CON_NGAY_NUA_VAO = "Còn %s ngày nữa, vào %s %s.";

    // late
    public static final String KHONG_CHIA_DUOC_CHO_0 = "Không chia được cho 0.";
    public static final String NO_BAN_NHAN_TRA_HET = "%s nợ bạn %s: nhắn “%s trả hết rồi”";
    public static final String BAN_NO_NHAN_DA_TRA = "Bạn nợ %s %s: nhắn “đã trả hết nợ %s”";
    public static final String BAN_XONG_VIEC_NAO_NHAN = "Bạn xong việc nào?\n• “%s” %s: nhắn “hủy lịch %s” để khỏi nhắc nữa\n• %s\nChưa đổi gì.";
    public static final String LATE_TEXT = "👍";
    public static final String HIEN_KHONG_CO_GI_DANG = 
            "Hiện không có gì đang chờ bạn xác nhận hay hủy, mình chưa đổi gì. Muốn bỏ khoản vừa ghi, nhắn “xóa khoản vừa rồi”. Muốn bỏ một lịch, nhắn “hủy lịch” kèm tên.";
    public static final String KHONG_CO_GI_DAU_CAN = "Không có gì đâu 😊 Cần nhắc việc hay ghi chi tiêu thì cứ nhắn mình.";
    public static final String CHAO_BAN_HOM_NAY_CAN = "Chào bạn 👋 Hôm nay cần mình nhắc việc gì không?";
    public static final String TAM_BIET_BAN_NHE = "Tạm biệt bạn nhé 👋";
    public static final String MINH_LA_BOT_NHAC_VIEC = 
            "Mình là bot nhắc việc và ghi chép cá nhân. Mình nhắc lịch, ghi thu chi, sổ nợ, ghi chú và gửi bản tin sáng. Nhắn /help để xem ví dụ.";
    public static final String MINH_GIUP_DUOC_NHAC_VIEC = 
            "Mình giúp được:\n• Nhắc việc: “nhắc mình mai 8h họp”\n• Thu chi: “ăn trưa 50k”, “tháng này tiêu bao nhiêu”\n• Nợ: “cho Nam mượn 300k”\n• Ghi chú: “lưu mã cửa 1234”\n• Thời tiết, tin tức: “mai có mưa không”\nNhắn /help để xem đầy đủ.";
    public static final String BAN_NHAN_GHI_NOI_DUNG = 
            "Bạn nhắn “ghi: nội dung cần lưu” hoặc “lưu lại …”. Muốn tìm lại, cứ hỏi tự nhiên, ví dụ “xe mình để đâu?”.";
    public static final String VI_SAO_CUON_LICH_HAY = "Vì sao cuốn lịch hay lo lắng? Vì ngày của nó đã được đếm sẵn 😄";
    public static final String NGHE_CO_VE_HOM_NAY = 
            "Nghe có vẻ hôm nay không dễ dàng. Bạn nghỉ một chút nhé. Nếu muốn, mình nhắc bạn giải lao, ví dụ “nhắc mình 15 phút nữa đi dạo”.";
    public static final String VIEC_NAY_MINH_CHUA_LAM = 
            "Việc này mình chưa làm được. Mình nhắc việc, ghi thu chi, sổ nợ, ghi chú, xem thời tiết và tin mới được. Nhắn /help để xem ví dụ.";
    public static final String VO_CHONG_CON_TRAI_GAI = 
            "(?:(?:vợ|chồng|con|con trai|con gái|mẹ|bố|ba|má|em|anh|chị|bé|ông|bà|người yêu|bạn trai|bạn gái)(?: (?:mình|tôi|tui|em|trai|gái))?(?: \\p{L}+)?|mình|tôi|tui|\\p{Lu}\\p{L}+)";
    public static final String BI_DI_UNG_THICH_GHET = 
            "(?U)^%s (?:bị )?(?:dị ứng|(?:thích|ghét|sợ)(?!.*\\b(?:này|đó|nó|kia)\\b)|học (?:lớp|trường)|làm (?:ở|tại|việc)|đi giày|mặc size|cao|nặng|tên|sinh (?:ngày|năm)) .+";

    private EverydayPhraseMessages() {
    }
}
