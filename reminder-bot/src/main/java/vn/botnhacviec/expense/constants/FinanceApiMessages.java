package vn.botnhacviec.expense.constants;

/** Câu trả lời của FinanceController. Chỗ %s được điền bằng formatted(). */
public final class FinanceApiMessages {

    // today
    public static final String KHONG_CO_TAI_KHOAN = "Không có tài khoản";

    // report
    public static final String KIEM_TRA_NGAY_DAU_VA = "Kiểm tra ngày đầu và ngày cuối.";
    public static final String KHONG_CO_CHUYEN_NAY = "Không có chuyến này.";

    // exportXlsx
    public static final String CHO_MOT_PHUT_TRUOC_KHI = "Chờ một phút trước khi xuất lại.";
    public static final String NGAY = "Ngày";
    public static final String LOAI = "Loại";
    public static final String DANH_MUC = "Danh mục";
    public static final String MO_TA = "Mô tả";
    public static final String SO_TIEN = "Số tiền (đ)";
    public static final String CHUYEN = "Chuyến";
    public static final String VI = "Ví";
    public static final String HOAN_CHI = "Hoàn chi";
    public static final String TU_NGAY = "Từ ngày";
    public static final String DEN_NGAY = "Đến ngày";
    public static final String THU_NHAP = "Thu nhập (đ)";
    public static final String CHI_RONG = "Chi ròng (đ)";
    public static final String CHENH_LECH = "Chênh lệch (đ)";
    public static final String TRA_NO_GOC_TINH_RIENG = "Trả nợ gốc, tính riêng (đ)";
    public static final String THU_HOI_NO_TINH_RIENG = "Thu hồi nợ, tính riêng (đ)";
    public static final String CHI_THEO_DANH_MUC = "Chi theo danh mục";
    public static final String NGAN_SACH_THANG_NAY = "Ngân sách tháng này";
    public static final String HAN_MUC = "Hạn mức (đ)";
    public static final String DA_CHI = "Đã chi (đ)";
    public static final String GIAO_DICH = "Giao dịch";
    public static final String TONG_HOP = "Tổng hợp";

    // trend
    public static final String CHON_TU_1_DEN_12 = "Chọn từ 1 đến 12 tháng.";

    // save
    public static final String NHAP_SO_DONG_NGUYEN_DUONG = "Nhập số đồng nguyên dương, tối đa 12 chữ số.";
    public static final String KIEM_TRA_MO_TA_LOAI = "Kiểm tra mô tả, loại và ngày giao dịch.";
    public static final String KHONG_CO_VI_NAY = "Không có ví này.";
    public static final String KHONG_CO_GIAO_DICH_NAY = "Không có giao dịch này.";

    // checkMutable
    public static final String KHONG_THE_SUA_TRUC_TIEP = "Không thể sửa trực tiếp khoản đã tách hoặc hoàn.";
    public static final String DU_LIEU_DA_DOI_HAY = "Dữ liệu đã đổi. Hãy tải lại.";

    // setLimit
    public static final String KIEM_TRA_LAI_THANG_VA = "Kiểm tra lại tháng và số tiền.";

    private FinanceApiMessages() {
    }
}
