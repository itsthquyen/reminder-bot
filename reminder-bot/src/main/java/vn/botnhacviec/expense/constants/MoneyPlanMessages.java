package vn.botnhacviec.expense.constants;

/** Câu trả lời của MoneyPlanService. Chỗ %s được điền bằng formatted(). */
public final class MoneyPlanMessages {

    // price
    public static final String CAN_SO_TIEN_KEM_DON = "Cần số tiền kèm đơn vị như 300k hoặc 2tr.";
    public static final String VUOT_GIOI_HAN_SO_TIEN = "Vượt giới hạn số tiền.";

    // walletName
    public static final String CHUA_GAN_VI = "Chưa gắn ví";

    // reversible
    public static final String DA_CO_THAY_DOI_CONG = "Đã có thay đổi công nợ sau hóa đơn. Không thể hoàn tác tự động.";

    // reversal
    public static final String HOAN_TAC_HOA_DON_BO = "Hoàn tác hóa đơn #%s · %s\nBỏ chi cá nhân %s · Hoàn sổ %s · %s";
    public static final String PHAI_THU = " · Phải thu ";
    public static final String KHONG_TIM_THAY_HOA_DON = "Không tìm thấy hóa đơn ứng hộ còn hiệu lực.";

    // reverse
    public static final String HOA_DON_DA_DUOC_HOAN = "Hóa đơn đã được hoàn tác.";
    public static final String INCONSISTENT_SHARED_BILL = "Inconsistent shared bill";
    public static final String DEBT_CHANGED_DURING_REVERSAL = "Debt changed during reversal";
    public static final String DA_HOAN_TAC_HOA_DON = "Đã hoàn tác hóa đơn #%s. Đã khôi phục số dư ví và các khoản phải thu. Lịch sử vẫn được giữ.";

    // parse
    public static final String MAC_DINH = " · Mặc định";
    public static final String VI = "Ví %s · %s%s";
    public static final String CHUA_GHI_CHI_XAC_NHAN = "Chưa ghi. Chỉ xác nhận khoản đã thực hiện.";
    public static final String TAO_VI = "Tạo ví ";
    public static final String SO_DU_DAU = " · Số dư đầu ";
    public static final String VI_DAU_TIEN_SE_LA = "\nVí đầu tiên sẽ là mặc định.";
    public static final String VI_DU_DOI_TEN_TIEN = "Ví dụ “đổi tên ví Tiền mặt thành Tiền túi”.";
    public static final String DOI_TEN_VI = "Đổi tên ví ";
    public static final String DAT_VI_MAC_DINH = "Đặt ví mặc định · ";
    public static final String LUU_TRU_VI = "Lưu trữ ví · ";
    public static final String CHON_HAI_VI_KHAC_NHAU = "Chọn hai ví khác nhau và số tiền dương. Chưa ghi.";
    public static final String VI_KHONG_DU_TIEN_CHUYEN = "Ví %s không đủ tiền chuyển và phí. Chưa ghi.";
    public static final String CHUYEN_NOI_BO = "Chuyển nội bộ ";
    public static final String PHI = " · Phí ";
    public static final String CON = " → còn ";
    public static final String CO = " → có ";
    public static final String VI_DU_CHUYEN_TU_SANG = "Ví dụ “chuyển 500k từ ví A sang ví B phí 3k”. Chưa ghi.";
    public static final String VI_DU_TOI_TRA_TIEN = "Ví dụ “tôi trả 900k tiền ăn chia đều tôi, Nam và Lan” hoặc “ứng hộ Nam 200k, Lan 100k”.";
    public static final String GHI_RO_CHIA_DEU_VA = "Ghi rõ “chia đều” và các tên.";
    public static final String BAN_DA_THANH_TOAN_TONG = "Bạn đã thanh toán tổng bao nhiêu?";
    public static final String CHI_GHI_MOT_TONG_TIEN = "Chỉ ghi một tổng tiền trước danh sách.";
    public static final String UNG_HO = "Ứng hộ";
    public static final String HOA_DON_CHUNG = "Hóa đơn chung";
    public static final String HAY_RUT_NGAN_MO_TA = "Hãy rút ngắn mô tả.";
    public static final String MOI_LAN_TOI_DA_15 = "Mỗi lần tối đa 15 người.";
    public static final String MOI_NGUOI_CAN_CO_SO = "Mỗi người cần có số tiền, ví dụ “ứng hộ Nam 200k, Lan 100k”.";
    public static final String SO_TIEN_MOI_PHAN_PHAI = "Số tiền mỗi phần phải dương và tổng tối đa 12 chữ số.";
    public static final String CHI_GHI_BAN_MOT_LAN = "Chỉ ghi bạn một lần trong danh sách chia đều.";
    public static final String TEN_BI_TRUNG_HOAC_CHUA = "Tên bị trùng hoặc chưa rõ. Hãy viết mỗi tên một lần, phân tách bằng dấu phẩy.";
    public static final String TEN_DE_NHAM_VOI_KHOAN = "Tên %s dễ nhầm với khoản phải thu có sẵn. Hãy kiểm tra tên và dấu.";
    public static final String SO_DU_CUA_SE_VUOT = "Số dư của %s sẽ vượt giới hạn.";
    public static final String CAN_IT_NHAT_MOT_NGUOI = "Cần ít nhất một người khác để ứng hộ.";
    public static final String CHIA_KHONG_TRON_DONG_GUI = "Chia không tròn đồng. Gửi số cụ thể, ví dụ “ứng hộ Nam 100k, Lan 101k”.";
    public static final String TIEN_RA = " · Tiền ra ";
    public static final String CHI_CUA_BAN = "\nChi của bạn ";
    public static final String UNG_HO_2 = " · Ứng hộ ";
    public static final String BAN_NHAN_PHAN_LE = " (bạn nhận phần lẻ)";
    public static final String NO_THEM = " nợ thêm ";
    public static final String CAU_NAY_CHUA_XAC_DINH = "Câu này chưa xác định giao dịch đã thực hiện hôm nay. Chưa ghi.";
    public static final String CA_NHAN = "Cá nhân";
    public static final String CHUYEN = "Chuyến #%s";
    public static final String CHI_GHI_SO_KHONG_CHUYEN = " · Chỉ ghi sổ, không chuyển tiền thật.";

    // commit
    public static final String DA_SANG_NGAY_KHAC_HAY = "Đã sang ngày khác. Hãy xem lại. Chưa ghi.";
    public static final String CHUYEN_DANG_MO_DA_THAY = "Chuyến đang mở đã thay đổi. Chưa ghi.";
    public static final String SO_DU_KHONG_CHUA_GHI = "Số dư không đủ. Chưa ghi.";
    public static final String DA_GHI_CHUYEN_VI_PHI = "Đã ghi chuyển ví #%s · %s → %s · %s\nPhí %s · Số dư nguồn %s";
    public static final String KHOAN_PHAI_THU_DA_THAY = "Khoản phải thu đã thay đổi. Chưa ghi, hãy gửi lại.";
    public static final String DA_GHI_HOA_DON_CHUNG = "Đã ghi hóa đơn chung #%s\n%s\nHỏi “ai nợ tôi?” hoặc “lịch sử ứng hộ”.";
    public static final String DA_GHI_KHOAN = "Đã ghi %s khoản.\n%s";
    public static final String INVALID_PLAN = "Invalid plan";
    public static final String DA_CAP_NHAT_VI = "Đã cập nhật ví.\n%s";

    // history
    public static final String PHI_2 = "%s · %s → %s · %s · phí %s";
    public static final String HISTORY_TEXT = "[Đã hoàn tác] ";
    public static final String TONG_UNG = "%s#%s · %s · %s · Tổng %s · Ứng %s";
    public static final String CHUYEN_GIUA_CAC_VI = "Chuyển giữa các ví";
    public static final String HOA_DON_UNG_HO = "Hóa đơn ứng hộ";
    public static final String CHUA_CO_DU_LIEU = " · Chưa có dữ liệu.";

    private MoneyPlanMessages() {
    }
}
