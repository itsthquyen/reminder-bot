package vn.botnhacviec.expense.constants;

/** Câu trả lời của ExpenseEntryService. Chỗ %s được điền bằng formatted(). */
public final class ExpenseEntryMessages {

    // renameEntry
    public static final String KHONG_TIM_THAY_GHI_CHU = "Không tìm thấy ghi chú #%s.";
    public static final String TIEU_DE_TOI_DA_KY = "Tiêu đề tối đa 250 ký tự. Chưa sửa.";
    public static final String KHONG_TIM_THAY_MUC_TRONG = "Không tìm thấy mục #%s trong sổ của bạn. Xem “chi tiết thu chi hôm nay” hoặc /ghichu.";
    public static final String KHONG_THE_DOI_TRUC_TIEP = "Không thể đổi trực tiếp tiêu đề khoản đã liên kết.";
    public static final String LOAI_GIAO_DICH_KHONG_KHOP = "Loại giao dịch không khớp. Chưa sửa.";
    public static final String KHOAN_DA_THAY_DOI_HAY = "Khoản đã thay đổi. Hãy xem lại trước khi sửa.";
    public static final String KHOAN_DA_THAY_DOI_CHUA = "Khoản đã thay đổi. Chưa sửa.";
    public static final String DA_SUA_TIEU_DE_KHOAN = "Đã sửa tiêu đề khoản %s #%s · %s · %s";

    // change
    public static final String KHOAN_NAY_DA_TACH_HOAN = "Khoản này đã tách, hoàn hoặc liên kết nên chưa sửa trực tiếp được. Hãy sửa trên web.";
    public static final String KHONG_TIM_THAY_KHOAN_NAY = "Không tìm thấy khoản này.";

    // moveEntry
    public static final String DA_SUA_KHOAN_SANG_NGAY = "Đã sửa khoản #%s sang ngày %s.";

    // flipEntry
    public static final String DA_SUA_KHOAN_THANH = "Đã sửa khoản #%s thành khoản %s.";

    // tagEntry
    public static final String DA_SUA_KHOAN_SANG_NHOM = "Đã sửa khoản #%s sang nhóm %s.";

    // correct
    public static final String VI_DU_SUA_KHOAN_12 = "Ví dụ “sửa khoản #12 45k”.";
    public static final String CHI_GUI_SO_TIEN_MOI = "Chỉ gửi số tiền mới, ví dụ “sửa khoản #12 45k”.";
    public static final String KHONG_THE_SUA_TRUC_TIEP = "Không thể sửa trực tiếp khoản đã tách hoặc hoàn.";
    public static final String DA_SUA_KHOAN_THANH_2 = "Đã sửa khoản #%s thành %s";

    private ExpenseEntryMessages() {
    }
}
