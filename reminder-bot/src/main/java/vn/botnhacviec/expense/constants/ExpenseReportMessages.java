package vn.botnhacviec.expense.constants;

/** Câu trả lời của ExpenseReportService. Chỗ %s được điền bằng formatted(). */
public final class ExpenseReportMessages {

    // largest
    public static final String CHUA_CO_KHOAN_CHI_NAO = "Chưa có khoản chi nào %s.";
    public static final String KHOAN_CHI_LON_NHAT = "📊 Khoản chi lớn nhất %s";
    public static final String XEM_THEO_NHOM_TONG_CHI = "\nXem theo nhóm: “tổng chi theo danh mục ";

    // average
    public static final String THANG_NAY_BAN_CHI_TRUNG = "📊 Tháng này bạn chi trung bình %s mỗi ngày · Tổng %s trong %s ngày.";

    // webAsk
    public static final String WEB_ASK_TEXT = "📊";

    // ask
    public static final String KIEM_TRA_LAI_KHOANG_NGAY = "Kiểm tra lại khoảng ngày.";
    public static final String HOI_DAP_CHI_TRA_CUU = "Hỏi đáp chỉ tra cứu. Mở Thu chi hoặc nhắn bot riêng để ghi giao dịch.";

    // addExpense
    public static final String KHAC = "Khác";

    // summary
    public static final String HAY_GHI_THANG_TRUOC_ROI = "Hãy ghi tháng trước rồi đến tháng sau trong cùng năm.";
    public static final String BAN_CHON_MOT_KHOANG_THANG = "Bạn chọn một khoảng tháng nhé.";
    public static final String BAN_CHON_NGAY_HOAC_THANG = 
            "Bạn chọn ngày hoặc tháng cụ thể, ví dụ “tổng chi 15/12/2026” hoặc “tổng chi tháng 12/2026”.";
    public static final String BAN_CHON_KHOANG_NGAY_HOAC = "Bạn chọn khoảng ngày hoặc một tháng nhé.";
    public static final String SUMMARY_TEXT = "📊 ";
    public static final String TAT_CA_GIAO_DICH = "Tất cả giao dịch";
    public static final String TOAN_KY = " · toàn kỳ";
    public static final String TONG_THU = "\nTổng thu ";
    public static final String TONG_CHI = "\nTổng chi ";
    public static final String GOC = " (gốc ";
    public static final String HOAN = ", hoàn ";
    public static final String CHENH_LECH_THU_CHI = "\nChênh lệch thu − chi ";
    public static final String KHOAN = " khoản";
    public static final String THU_THEO_NGUON = "\nThu theo nguồn";
    public static final String CHI_THEO_DANH_MUC = "\nChi theo danh mục";
    public static final String CHI_TINH_KHOAN_DA_GHI = "\nChỉ tính khoản đã ghi, chưa gồm số dư ban đầu.";
    public static final String UNG_HO = "\nỨng hộ ";
    public static final String THU_HOI_NO = "\nThu hồi nợ ";
    public static final String TACH_KHOI_THU_NHAP = " · Tách khỏi thu nhập";
    public static final String TRA_NO_GOC = "\nTrả nợ gốc ";
    public static final String TONG_TIEN_RA = " · Tổng tiền ra ";
    public static final String CON_KHOAN_KHAC_TONG_DA = "\n… còn khoản khác, tổng đã tính đủ.";
    public static final String HOAN_2 = " · Hoàn +";
    public static final String CON_KY_KHAC_TONG_DA = "\n… còn kỳ khác, tổng đã tính đủ.";

    private ExpenseReportMessages() {
    }
}
