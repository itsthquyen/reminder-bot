package vn.botnhacviec.conversation.constants;

/** Câu trả lời của PhraseTeachingService. Chỗ %s được điền bằng formatted(). */
public final class PhraseTeachingMessages {

    // offer
    public static final String DAY_CAU_NAY = "🎓 Dạy câu này";
    public static final String GUI_CAU_NAY_DE_DAY = "📨 Gửi câu này để dạy bot";

    // start
    public static final String NUT_DA_HET_HAN_DUNG = "Nút đã hết hạn. Dùng /hoc để dạy lại nhé.";
    public static final String BAN_MUON_MINH_HIEU_CAU = 
            "Bạn muốn mình hiểu câu đó thế nào? Gửi một câu như “mai 8h họp nhóm” hoặc “tìm xe”. Nhắn “hủy” để bỏ qua.";

    // control
    public static final String XEM_DAHOC_ROI_NHAN_QUEN = "Xem /dahoc rồi nhắn /quen kèm mã mẫu, ví dụ /quen 12.";
    public static final String VI_DU_THU_DO_XE = "Ví dụ /thu đỗ xe B2";
    public static final String MINH_KHONG_HIEN_THI_THU = "Mình không hiển thị thử nội dung mật khẩu.";
    public static final String CHUA_CO_MAU_KHOP = "Chưa có mẫu khớp.";
    public static final String HIEU_LA = "Hiểu là “%s”";
    public static final String CHI_XEM_THU_CHUA_THAY = "🧪 Chỉ xem thử, chưa thay đổi dữ liệu.\n%s\n%s";
    public static final String DA_HUY_CHUA_HOC_MAU = "Đã hủy, chưa học mẫu nào.";
    /** Đứng trước câu mà AI đoán và người dùng đã bấm Đúng. */
    public static final String BY_AI = "🤖 ";
    public static final String DA_HET_THOI_GIAN_DAY = "Đã hết thời gian dạy câu này. Nhắn /hoc để bắt đầu lại.";

    // describe
    public static final String LUU_GHI_CHU = "📝 Lưu ghi chú";
    public static final String TRA_CUU_THONG_TIN = "🔍 Tra cứu thông tin";
    public static final String XEM_LICH = "📅 Xem lịch";
    public static final String XEM_GHI_CHU = "📖 Xem ghi chú";
    public static final String KHONG_THUC_HIEN = "Không thực hiện";
    public static final String GHI_SO_NHU_KHI_BAN = "💸 Ghi sổ như khi bạn tự nhắn “%s”";
    public static final String CHUA_CO_YEU_CAU_RO = "Chưa có yêu cầu rõ. Dùng “nhắc tôi …” để đặt lịch, “ghi: …” để lưu hoặc “tìm …” để tra cứu.";
    public static final String CHUA_RO_CACH_XU_LY = "Chưa rõ cách xử lý. Hãy thêm giờ, “ghi:” hoặc “tìm”.";
    public static final String DAT_NHAC = "⏰ Đặt nhắc %s — %s%s";

    // teach
    public static final String CHON_CAU_RIENG_DAI_2 = 
            "Chọn câu riêng dài 2–100 ký tự, nghĩa tối đa 500 ký tự. Không dùng lệnh, câu sửa, xóa hoặc xác nhận làm mẫu.";
    public static final String MINH_KHONG_HOC_MAU_CHUA = "Mình không học mẫu chứa mật khẩu. Bạn dùng ví dụ khác nhé.";
    public static final String DAT_CUOI_CAU_MAU_VA = 
            "Đặt {x} ở cuối câu mẫu và dùng đúng một lần trong nghĩa. Ví dụ học: đỗ xe {x} = ghi: xe mình để ở {x}";
    public static final String BAN_DA_CO_MAU_XEM = "Bạn đã có 100 mẫu. Xem /dahoc để bỏ mẫu ít dùng.";
    public static final String CHUA = "Chưa";
    public static final String THAY_NGHIA_CU_CUA = "Thay nghĩa cũ của";
    public static final String HOC_CACH_HIEU = "Học cách hiểu";
    public static final String PHAN_SE_DUOC_THAY_BANG = "Phần {x} sẽ được thay bằng nội dung bạn nhập.";
    public static final String CHI_LUU_MAU_CHUA_THUC = "%s “%s” → “%s”?\n%s\nChỉ lưu mẫu, chưa thực hiện.";

    // list
    public static final String CHUA_CO_MAU_NAO_NHAN = "Chưa có mẫu nào. Nhắn /hoc để xem ví dụ.";
    public static final String HET_DANH_SACH_XEM_DAHOC = "Hết danh sách. Xem /dahoc.";
    public static final String MAU_DA_HOC = "🎓 Mẫu đã học (%s)\n";
    public static final String QUEN_MOT_MAU_BANG_KEM = "\nQuên một mẫu bằng /quen kèm mã.";

    // forget
    public static final String QUEN_MAU_LICH_VA_GHI = "Quên mẫu “%s”? Lịch và ghi chú đã tạo vẫn được giữ.";
    public static final String KHONG_CO_MAU_NAY_TRONG = "Không có mẫu này trong /dahoc của bạn.";

    // prompt
    public static final String XAC_NHAN_TRONG_5_PHUT = "%s\nXác nhận trong 5 phút.";
    public static final String QUEN_MAU = "🗑️ Quên mẫu";
    public static final String HOC_CACH_NAY = "✅ Học cách này";
    public static final String HUY = "❌ Hủy";

    // press
    public static final String YEU_CAU_KHONG_CON_HIEU = "Yêu cầu không còn hiệu lực.";
    public static final String DA_HUY_KHONG_THAY_DOI = "Đã hủy, không thay đổi mẫu.";
    public static final String MAU_DA_THAY_DOI_BAN = "Mẫu đã thay đổi. Bạn xem lại /dahoc nhé.";
    public static final String DA_QUEN_MAU_NAY = "Đã quên mẫu này.";
    public static final String DA_HOC_MAU_NHAN_THU = "Đã học mẫu #%s. Nhắn /thu kèm câu để thử.";

    private PhraseTeachingMessages() {
    }
}
