package vn.botnhacviec.personalfile.constants;

/** Câu trả lời của DocumentTextExtractor. Chỗ %s được điền bằng formatted(). */
public final class DocumentTextExtractorMessages {

    // extract
    public static final String TEP_CAN_NHO_HON_1 = "Tệp cần nhỏ hơn 1,8 MB.";
    public static final String PDF_CAN_MO_KHOA_VA = "PDF cần mở khóa và tối đa 80 trang.";
    public static final String CHI_NHAN_VAN_BAN_UTF = "Chỉ nhận văn bản UTF-8.";
    public static final String HO_TRO_PDF_DOCX_XLSX = "Hỗ trợ PDF, DOCX, XLSX, CSV và TXT.";
    public static final String TEP_CHUA_QUA_NHIEU_PHAN = "Tệp chứa quá nhiều phần.";
    public static final String TEP_GIAI_NEN_QUA_LON = "Tệp giải nén quá lớn.";
    public static final String KHONG_TIM_THAY_DU_LIEU = "Không tìm thấy dữ liệu trong tệp.";
    public static final String KHONG_DOC_DUOC_TEP_KIEM = "Không đọc được tệp. Kiểm tra định dạng và mật khẩu.";

    // receipt
    public static final String CHI_HOA_DON = "chi hóa đơn %sđ";

    private DocumentTextExtractorMessages() {
    }
}
