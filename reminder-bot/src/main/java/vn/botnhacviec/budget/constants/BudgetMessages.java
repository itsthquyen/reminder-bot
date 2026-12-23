package vn.botnhacviec.budget.constants;

/** Câu trả lời của BudgetService. Chỗ %s được điền bằng formatted(). */
public final class BudgetMessages {

    // setLimit
    public static final String DANH_MUC_HOAC_SO_TIEN = "Danh mục hoặc số tiền không hợp lệ.";

    // describe
    public static final String NEU_CHI_THEM = " · Nếu chi thêm %s";
    public static final String VUOT = " · Vượt ";
    public static final String CON = " · Còn ";
    public static final String DA_CHI = "%s · Đã chi %s / %s%s%s%s";

    // outlook
    public static final String VUOT_2 = "🔴 Vượt %s";
    public static final String DA_HET_HAN_MUC = "🔴 Đã hết hạn mức";
    public static final String DA_DUNG = "🟠 Đã dùng %s%%";
    public static final String CO_THE_VUOT_CUOI_THANG = "🟡 Có thể vượt cuối tháng";
    public static final String DU_BAO = " · Dự báo ";
    public static final String NGAY_TU_HOM_NAY = "/ngày từ hôm nay";
    public static final String CHUA_DAT_HAN_MUC_THU = "Chưa đặt hạn mức. Thử “đặt ngân sách ăn uống 3tr tháng này”.";
    public static final String NGAN_SACH = "Ngân sách %s\n%s";

    // warning
    public static final String HAN_MUC = "\nHạn mức ";

    // handle
    public static final String DA_DOI_THANG_CHUA_LUU = "Đã đổi tháng. Chưa lưu hạn mức.";
    public static final String DA_BO_HAN_MUC_THANG = "Đã bỏ hạn mức %s tháng %s.";
    public static final String DA_LUU_HAN_MUC_THANG = "Đã lưu hạn mức tháng %s · %s %s.";
    public static final String DA_LUU_QUY_TAC_CHI = "Đã lưu quy tắc %s → %s. Chỉ áp dụng cho khoản chi mới.";
    public static final String DA_BO_QUY_TAC_CAC = "Đã bỏ quy tắc. Các khoản cũ vẫn giữ danh mục.";
    public static final String QUY_TAC_CHI_TIEU = "Quy tắc chi tiêu";
    public static final String KHONG_TIM_THAY_QUY_TAC = "Không tìm thấy quy tắc của bạn.";
    public static final String BO_QUY_TAC_NHAN_DONG = "Bỏ quy tắc %s? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String VI_DU_LAN_NAO_GRAB = "Ví dụ “lần nào Grab cũng xếp Đi lại”. Không dùng từ khóa lệnh làm mẫu.";
    public static final String DA_DU_50_QUY_TAC = "Đã đủ 50 quy tắc. Nhắn “quy tắc chi tiêu” để kiểm tra.";
    public static final String KHOAN_CHI_MOI_CO_CUM = "Khoản chi mới có cụm “%s” sẽ vào %s. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
    public static final String KHONG_THAY_HAN_MUC_CAN = "Không thấy hạn mức cần bỏ trong tháng này.";
    public static final String BO_HAN_MUC_THANG_NHAN = "Bỏ hạn mức %s tháng %s? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String CHUA_LUU_VI_DU_DAT = "Chưa lưu. Ví dụ “đặt ngân sách ăn uống 3tr tháng này”.";
    public static final String DAT_HAN_MUC_THANG_LA = "Đặt hạn mức %s tháng %s là %s cho cá nhân và mọi chuyến? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String DANH_MUC_HO_TRO_GOM = "Danh mục hỗ trợ gồm %s.";
    public static final String GUI_MOT_SO_TIEN_MUON = "Gửi một số tiền muốn thử. Chưa ghi chi.";
    public static final String CHUA_DAT_HAN_MUC_PHU = "Chưa đặt hạn mức phù hợp tháng %s.";
    public static final String NGAN_SACH_MOI_CHUYEN_VA = "Ngân sách %s · mọi chuyến và cá nhân";
    public static final String CHI_MO_PHONG_CHUA_GHI = "\nChỉ mô phỏng, chưa ghi chi.";

    private BudgetMessages() {
    }
}
