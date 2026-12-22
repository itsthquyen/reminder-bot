package vn.botnhacviec.expense.constants;

/** Câu trả lời của ExpenseEntryEditService. Chỗ %s được điền bằng formatted(). */
public final class ExpenseEntryEditMessages {

    // combined
    public static final String CHUA_GHI_VI_DU_TONG = "Chưa ghi. Ví dụ “tổng 200k gồm bánh 80k và sữa 120k”.";
    public static final String TONG_KHONG_HOP_LE = "Tổng không hợp lệ.";
    public static final String CHUA_GHI_GUI_TUNG_PHAN = "Chưa ghi. Gửi từng phần kèm tên và số tiền.";
    public static final String VUOT_TONG_GOC_CHUA_GHI = "Vượt tổng gốc %s. Chưa ghi.";
    public static final String CHUA_PHAN_LOAI = "Chưa phân loại";
    public static final String CA_NHAN = " · Cá nhân";
    public static final String CHUYEN = " · Chuyến #%s";
    public static final String MOT_HOA_DON = "Một hóa đơn · %s%s";
    public static final String DANH_SACH_QUA_DAI_CHUA = "Danh sách quá dài. Chưa ghi.";
    public static final String CHUA_GHI_NHAN_DONG_HOAC = "%s\nChưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
    public static final String NGAY_HOAC_CHUYEN_DA_DOI = "Ngày hoặc chuyến đã đổi. Chưa ghi.";
    public static final String HOA_DON_NHIEU_PHAN = "Hóa đơn nhiều phần";
    public static final String DA_GHI_MOT_HOA_DON = "Đã ghi một hóa đơn #%s · %s";

    // changePart
    public static final String CHON_DUNG_TEN_MOT_PHAN = "Chọn đúng tên một phần trong hóa đơn. Chưa ghi.";
    public static final String SO_TIEN_CHUA_RO_GHI = "Số tiền chưa rõ. Chưa ghi.";
    public static final String SO_TIEN_KHONG_HOP_LE = "Số tiền không hợp lệ.";
    public static final String DOI_THANH_NHAN_GIU_TONG = "Đổi %s thành %s? Nhắn “giữ tổng” %s hoặc “đổi tổng” thành %s.";
    public static final String KHONG_DU_PHAN_CHUA_LOAI = "Không đủ phần chưa phân loại để giữ tổng hoặc vượt giới hạn. Chưa ghi.";
    public static final String XAC_NHAN_SUA_THANH_TONG = "Xác nhận sửa %s thành %s, tổng %s, chưa phân loại %s? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String DA_SUA_HOA_DON_TONG = "Đã sửa hóa đơn #%s · Tổng %s";

    // metadata
    public static final String MINH_CHUA_THAY_DOI_GI = "Mình chưa thay đổi gì. Hãy ghi rõ ngày, chuyến hoặc danh mục.";
    public static final String CHUA_RO_GIAO_DICH_TRA = "Chưa rõ giao dịch. Trả lời tin gốc hoặc mở lại khoản bạn muốn sửa.";
    public static final String KHOAN_DA_TACH_HOAC_HOAN = "Khoản đã tách hoặc hoàn phải giữ liên kết với giao dịch gốc. Chưa sửa.";
    public static final String KHONG_GHI_GIAO_DICH_TUONG = "Không ghi giao dịch tương lai.";
    public static final String NGAY = "ngày %s";
    public static final String SO_CA_NHAN = "sổ cá nhân";
    public static final String HAY_GHI_TEN_CHUYEN_CU = "Hãy ghi tên chuyến cụ thể.";
    public static final String CO_NHIEU_CHUYEN_TRUNG_TEN = "Có nhiều chuyến trùng tên. Mở web để chọn theo mã.";
    public static final String CHUYEN_MOI = "chuyến mới ";
    public static final String CHUYEN_2 = "chuyến ";
    public static final String GIU_NGUYEN_CHUYEN_DANG_MO = "%s (giữ nguyên chuyến đang mở)";
    public static final String VI_DU_KHOAN_NAY_LA = "Ví dụ “khoản này là hôm qua”, “khoản này là ăn uống” hoặc “gắn khoản này vào chuyến Đà Nẵng”.";
    public static final String DANH_MUC = "danh mục %s";
    public static final String NHAN_DONG_HOAC_HUY_TRONG = "%s\nNhắn “đồng ý” hoặc “hủy” trong 5 phút. Chưa ghi.";
    public static final String NGAY_2 = "ngày ";
    public static final String DANH_MUC_2 = "danh mục ";
    public static final String DA_SUA = "Đã sửa %s";

    // handle
    public static final String CON_LAI_LA = "còn lại là %s";
    public static final String TRONG_DO = "trong đó %s";
    public static final String CHUA_THAY_DOI_GIAO_DICH = "Chưa thay đổi giao dịch.";
    public static final String CHI_GUI_MOT_SO_TIEN = "Chỉ gửi một số tiền hợp lệ. Chưa ghi.";
    public static final String BAN_MUON_SUA_KHOAN_NAO = "Bạn muốn sửa khoản nào? Chưa ghi.";
    public static final String CHUA_XAC_DINH_DUOC_MOT = "Chưa xác định được một giao dịch phù hợp. Xem chi tiết rồi chọn mã khoản.";
    public static final String MINH_CHUA_BIET_BAN_MUON = 
            "Mình chưa biết bạn muốn sửa mục nào. Hãy chọn một giao dịch trước, ví dụ “sửa khoản #12 45k”. Chưa ghi.";
    public static final String CHON_KHOAN_CHI_CAN_TACH = "Chọn khoản chi cần tách hoặc hoàn.";
    public static final String CHI_GUI_TEN_CHO_PHAN = "Chỉ gửi tên cho phần còn lại.";
    public static final String KHOAN_NAY_KHONG_CO_PHAN = "Khoản này không có phần nào chưa phân loại.";
    public static final String KHOAN_DA_HOAN_TIEN_KHONG = "Khoản đã hoàn tiền không thể tách.";
    public static final String VI_DU_TRONG_DO_KHACH = "Ví dụ “trong đó 800k khách sạn, 600k vé xe”. Chưa tách.";
    public static final String VUOT_TONG_GOC_CHUA_TACH = "Vượt tổng gốc %s. Chưa tách.";
    public static final String TACH = "Tách #%s · %s";
    public static final String DANH_SACH_QUA_DAI_HAY = "Danh sách quá dài. Hãy rút ngắn tên các phần.";
    public static final String KHOAN_NAY_DA_TACH_CHUA = "Khoản này đã tách. Chưa thể hoàn từng phần.";
    public static final String TIEN_HOAN_VUOT_GIA_TRI = "Tiền hoàn vượt giá trị còn lại %s. Chưa ghi.";
    public static final String HOAN_CHO_CHI_RONG_CON = "Hoàn %s cho #%s %s. Chi ròng còn %s";
    public static final String KHONG_THE_SUA_TRUC_TIEP = "Không thể sửa trực tiếp khoản đã tách hoặc hoàn.";
    public static final String SO_TIEN_QUA_LON = "Số tiền quá lớn.";
    public static final String DOI_TU_THANH = "Đổi #%s %s từ %s thành %s";
    public static final String DA_GHI = "Đã ghi · %s";

    private ExpenseEntryEditMessages() {
    }
}
