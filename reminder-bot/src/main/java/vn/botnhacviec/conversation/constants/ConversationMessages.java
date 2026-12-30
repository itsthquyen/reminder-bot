package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ConversationService. Chỗ %s được điền bằng formatted(). */
public final class ConversationMessages {

    /** Tên đặt cho ảnh gửi thẳng, nền tảng không cho biết tên tệp. */
    public static final String ANH_GUI = "anh.jpg";

    // route
    public static final String CHUA_CAU_HINH_KENH = "Chưa cấu hình kênh %s";
    public static final String TAI_KHOAN_DANG_BI_KHOA = "Tài khoản đang bị khóa.";
    public static final String CHAT_DA_KHOA_VAO_CAI = "🔒 Chat đã khóa. Vào Cài đặt trên web và chọn Mở chat %s.";
    public static final String BAN_GUI_QUA_NHANH_VUI = "Bạn gửi quá nhanh. Vui lòng thử lại sau một phút.";
    public static final String KHONG_TAI_DUOC_TEP = "Không tải được tệp.";
    public static final String DA_LUU_TAI_LIEU_NHAN = "Đã lưu tài liệu #%s · %s\nNhắn “tìm tài liệu” kèm từ khóa.";
    public static final String DA_HET_DUNG_LUONG_ANH = "Đã hết dung lượng ảnh. Xóa bớt ảnh trong /ghichu để tiếp tục.";
    public static final String KHONG_TAI_DUOC_ANH_VUI = "Không tải được ảnh. Vui lòng gửi lại ảnh tối đa 10 MiB.";
    public static final String BAN_GUI_TIN_NHAN_CHU = "Bạn gửi tin nhắn chữ hoặc ảnh PNG, JPG, WebP, GIF nhé. Có thể gửi ảnh dưới dạng tệp.";
    public static final String TIN_NHAN_DAI_QUA_KY = "Tin nhắn dài quá 4000 ký tự. Bạn rút ngắn rồi gửi lại nhé.";
    public static final String KHONG_CO_LUA_CHON_HOP = "Không có lựa chọn hợp lệ. Hãy mở lại danh sách hoặc gửi số tiền kèm đơn vị.";
    public static final String DA_HUY_BAN_NHAP_CHUA = "Đã hủy bản nháp, chưa lưu.";
    public static final String KHONG_DUNG_LOAI_BAN_NHAP = "Không đúng loại bản nháp. Chưa lưu.";
    public static final String GIO_DA_QUA_HOAC_LICH = "Giờ đã qua hoặc lịch đã thay đổi. Hãy chọn giờ lại. Chưa lưu.";
    public static final String KHONG_CO_BAN_NHAP_CON = "Không có bản nháp còn hiệu lực. Chưa lưu.";
    public static final String CHUA_CO_NGAY_SINH_NHAT = "Chưa có ngày sinh nhật này.";
    public static final String DA_QUEN_NGU_CANH_TAM = "Đã quên ngữ cảnh tạm. Sổ, ghi chú và lịch vẫn được giữ.";
    public static final String ANH = "Ảnh #%s";
    public static final String KHONG_CO_ANH_VI_TRI = "Không có ảnh ở vị trí đó. Hãy tìm lại ảnh.";
    public static final String KHONG_TIM_THAY_MUC_NAY = "Không tìm thấy mục này trong các ghi chú của bạn.";
    public static final String MINH_KHONG_THAY_BAN_LUU = "Mình không thấy bạn lưu thông tin này. Thử tìm bằng /tim kèm từ khóa nhé.";
    public static final String CAU_SAU_KHI_AP_DUNG = "Câu sau khi áp dụng mẫu quá dài. Bạn rút ngắn rồi thử lại nhé.";
    public static final String ANH_DA_LUU_GAN_NHAT = "📸 Ảnh đã lưu gần nhất #%s";
    public static final String MINH_CHUA_LUU_ANH_NAO = "Mình chưa lưu ảnh nào của bạn. Bạn gửi lại ảnh nhé.";
    public static final String MINH_KHONG_TAO_HAY_THAY = "Mình không tạo hay thay đổi gì. Bạn có thể xem lại bằng /list hoặc /ghichu.";
    public static final String MINH_KHONG_THAY_BAN_LUU_2 = "🤔 Mình không thấy bạn lưu thông tin này. Bạn có thể nhắn “lưu lại …” kèm nội dung.";

    // handleButton
    public static final String CHI_XAC_NHAN_TRONG_CHAT = "Chỉ xác nhận trong chat riêng.";
    public static final String LUA_CHON_NAY_DA_HET = "Lựa chọn này đã hết hạn. Bạn nhắn lại nhé.";
    public static final String CHI_DAY_BOT_TRONG_CHAT = "Chỉ dạy bot trong chat riêng.";
    public static final String CHI_GUI_CAU_TRONG_CHAT = "Chỉ gửi câu trong chat riêng.";
    public static final String NUT_DA_HET_HAN_NHAN = "Nút đã hết hạn. Nhắn lại câu đó rồi bấm gửi nhé.";
    public static final String CHI_XAC_NHAN_XOA_TRONG = "Chỉ xác nhận xóa trong chat riêng.";

    // answerSpoken
    public static final String HEARD = "🎙️ %s";

    // recognized
    public static final String KHONG_THE_TAO_BAN_NHAP = "Không thể tạo bản nháp từ nội dung trống, quá dài hoặc nhạy cảm. Chưa lưu.";
    public static final String CAU_NAY_CO_VE_KHONG = "🎙️ %s\nCâu này có vẻ không phải khoản bạn vừa thu hay chi nên chưa ghi.";
    public static final String HEARD_LINE = "🎙️ %s\n";
    public static final String RECEIPT_MARK = "🧾 ";
    public static final String NHAN = "Nhắn “ừ”";
    public static final String HEARD_THEN_REPLY = "🎙️ %s\n%s";
    public static final String CHUA_GHI_CAN_MOT_TONG = 
            "Chưa ghi. Cần một tổng tiền rõ ràng. Với ảnh chuyển khoản, gửi lại kèm /ocr thu hoặc /ocr chi.%s";

    // sendPhoto
    public static final String KHONG_GUI_LAI_DUOC_ANH = "Không gửi lại được ảnh #%s lúc này.";

    public static final String REMIND_WHAT = "Bạn muốn mình nhắc việc gì? Nhắn cả câu nhé, ví dụ “14h mai nhắc mình nộp báo cáo”. Mình chưa đặt lịch.";

    public static final String READ_RECEIPT = "🧾 Đọc hóa đơn";
    public static final String PHOTO_GONE = "Mình không còn giữ ảnh vừa rồi. Bạn gửi lại ảnh kèm chữ “đọc hóa đơn” nhé.";

    private ConversationMessages() {
    }
}
