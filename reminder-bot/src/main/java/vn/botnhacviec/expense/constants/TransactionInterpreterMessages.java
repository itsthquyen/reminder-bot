package vn.botnhacviec.expense.constants;

/** Câu trả lời của TransactionInterpreterService. Chỗ %s được điền bằng formatted(). */
public final class TransactionInterpreterMessages {

    // prepare
    public static final String CHI_GUI_CAC_KHOAN_THU = "Chỉ gửi các khoản thu chi hôm nay, không kèm thông tin nhạy cảm, chuyển ví hoặc vay nợ.";
    public static final String GUI_TOI_DA_12_KHOAN = "Gửi tối đa 12 khoản, có đơn vị k, tr hoặc đ.";
    public static final String SO_TIEN_KHONG_HOP_LE = "Số tiền không hợp lệ.";
    public static final String SO_TIEN_NGOAI_GIOI_HAN = "Số tiền ngoài giới hạn.";
    public static final String CAN_GHI_RO_SO_TIEN = "Cần ghi rõ số tiền từng khoản, ví dụ “/ai ăn sáng 30k, nhận lương 12tr”.";
    public static final String CHI_PHAN_LOAI_CAC_MOC = "Chỉ phân loại các mốc tiền trong câu hiện tại.";
    public static final String PHAN_HOI_AI_QUA_DAI = "Phản hồi AI quá dài.";
    public static final String AI_CHUA_XAC_DINH_DU = "AI chưa xác định đủ các khoản.";
    public static final String PHAN_HOI_AI_KHONG_KHOP = "Phản hồi AI không khớp các số tiền.";
    public static final String AI_DUA_RA_NOI_DUNG = "AI đưa ra nội dung không có trong tin nhắn.";
    public static final String AI_KHONG_PHAN_HOI_DUNG = "AI không phản hồi đúng định dạng. Hãy gửi lại hoặc dùng danh sách từng dòng.";
    public static final String AI_DANG_TAT_TACH_TUNG = "AI đang tắt. Tách từng khoản bằng dấu chấm phẩy.";
    public static final String TACH_MOI_KHOAN_KEM_MOT = "Tách mỗi khoản kèm một số tiền.";
    public static final String AI_DANG_TAT_GHI_RO = "AI đang tắt. Ghi rõ “thu” hoặc “chi” trước từng khoản.";
    public static final String QUY_TAC_CUC_BO_AI = "Quy tắc cục bộ · AI đang tắt";

    // fail
    public static final String CHUA_GHI = "%s Chưa ghi.";

    private TransactionInterpreterMessages() {
    }
}
