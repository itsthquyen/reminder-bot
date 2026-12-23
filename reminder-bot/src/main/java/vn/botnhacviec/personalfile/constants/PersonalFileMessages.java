package vn.botnhacviec.personalfile.constants;

/** Câu trả lời của PersonalFileService. Chỗ %s được điền bằng formatted(). */
public final class PersonalFileMessages {

    // store
    public static final String TEN_TEP_TOI_DA_KY = "Tên tệp tối đa 150 ký tự.";
    public static final String KHONG_DU_DUNG_LUONG = "Không đủ dung lượng.";

    // download
    public static final String KHONG_CO_TEP = "Không có tệp.";

    // recognize
    public static final String MAY_CHU_CHUA_CAU_HINH = "Máy chủ chưa cấu hình nhận dạng. Hãy gửi văn bản.";
    public static final String TEP_NHAN_DANG_TOI_DA = "Tệp nhận dạng tối đa 1,8 MB.";
    public static final String DANG_DOC_MOT_TEP_KHAC = "Đang đọc một tệp khác. Hãy thử lại sau.";
    public static final String KHONG_NHAN_DANG_DUOC_HAY = "Không nhận dạng được. Hãy thử tệp rõ hơn.";
    public static final String KHONG_TIM_THAY_NOI_DUNG = "Không tìm thấy nội dung.";
    public static final String KIEM_TRA_CONG_CU_NHAN = "Kiểm tra công cụ nhận dạng trên máy chủ.";
    public static final String DA_DUNG_NHAN_DANG = "Đã dừng nhận dạng.";

    private PersonalFileMessages() {
    }
}
