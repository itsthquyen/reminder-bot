package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ItemDeletionService. Chỗ %s được điền bằng formatted(). */
public final class ItemDeletionMessages {

    // askDelete
    public static final String KHONG_CO_ANH_TRONG_MUC = "Không có ảnh trong mục vừa xem. Mình chưa xóa gì.";
    public static final String MA_DO_KHONG_NAM_TRONG = "Mã đó không nằm trong kết quả vừa xem. Mình chưa xóa gì. Bạn tìm lại ghi chú nhé.";
    public static final String BAN_MUON_XOA_GHI_CHU = "Bạn muốn xóa ghi chú nào? Chọn một mã %s. Mình sẽ hỏi lại trước khi xóa.";
    public static final String LICH_NAY_KHONG_CON_CHO = "Lịch này không còn chờ nhắc. Mình chưa xóa gì.";
    public static final String CA_LICH_NHAC_LAP = "cả lịch nhắc lặp";
    public static final String LOI_NHAC = "lời nhắc";
    public static final String BAN_MUON_HUY_VAO = "Bạn muốn hủy %s #%s vào %s?";
    public static final String KHONG_CO_GHI_CHU_MINH = "Không có ghi chú #%s. Mình chưa xóa gì.";
    public static final String ANH_CUNG_CHU_THICH_VA = "ảnh #%s cùng chú thích và bản sao lưu trong bot";
    public static final String GHI_CHU = "ghi chú #%s";
    public static final String BAN_MUON_XOA_VINH_VIEN = "Bạn muốn xóa vĩnh viễn %s?";
    public static final String MUC_DA_THAY_DOI_TU = "Mục đã thay đổi từ lúc bạn xem. Chưa xóa gì, hãy mở lại danh sách.";

    // askNote
    public static final String GO_XOAGHICHU_KEM_MA_TRONG = "Gõ /xoaghichu kèm mã trong /ghichu, ví dụ /xoaghichu 12.";

    // askReminders
    public static final String BAN_MUON_XOA_LICH_NHAC = "Bạn muốn xóa %s lịch nhắc sau?";
    public static final String KHONG_CO_VIEC_SO_CHUA = "Không có việc số %s. Chưa xóa gì. Bạn xem lại /list nhé.";
    public static final String DA_AN_NOI_DUNG = "(đã ẩn nội dung)";
    public static final String HUY_CA_LICH_LAP = " (hủy cả lịch lặp)";
    public static final String DANH_SACH_QUA_DAI_DE = "Danh sách quá dài để xác nhận. Bạn chia thành vài lần /xoa nhé.";

    // prompt
    public static final String TRONG_5_PHUT_CHON_NUT = "%s\nTrong 5 phút, chọn nút bên dưới hoặc nhắn “xác nhận xóa” hay “hủy”.";
    public static final String XAC_NHAN_XOA = "🗑️ Xác nhận xóa";
    public static final String HUY = "❌ Hủy";

    // pressDelete
    public static final String DA_HUY_YEU_CAU_XOA = "Đã hủy yêu cầu xóa. Dữ liệu vẫn giữ nguyên.";
    public static final String NUT_NAY_DA_HET_HAN = "Nút này đã hết hạn hoặc yêu cầu đã được xử lý.";

    // confirmDelete
    public static final String CHUA_CO_YEU_CAU_XOA = "Chưa có yêu cầu xóa hợp lệ hoặc yêu cầu đã hết hạn. Mình chưa xóa gì.";
    public static final String MUC_NAY_DA_THAY_DOI = "Mục này đã thay đổi hoặc không còn tồn tại. Mình chưa xóa gì.";
    public static final String DA_HUY_LICH_NHAC = "Đã hủy %s lịch nhắc.";
    public static final String DA_HUY_LICH_NHAC_2 = "Đã hủy lịch nhắc #";
    public static final String DA_XOA_VINH_VIEN_GHI = "Đã xóa vĩnh viễn ghi chú #";

    private ItemDeletionMessages() {
    }
}
