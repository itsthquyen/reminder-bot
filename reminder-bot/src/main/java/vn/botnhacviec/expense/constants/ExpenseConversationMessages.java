package vn.botnhacviec.expense.constants;

/** Câu trả lời của ExpenseConversationService. Chỗ %s được điền bằng formatted(). */
public final class ExpenseConversationMessages {

    // handle
    public static final String MA_KHONG_KHOP_HOAC_DA = "Mã không khớp hoặc đã hết hạn. Chưa ghi.";
    public static final String TIN_ZALO_THIEU_MA_GIAO = 
            "Tin Zalo thiếu mã giao dịch. Chưa ghi. Nếu đây là yêu cầu mới, nhắn “xác nhận %s” trong 5 phút.";
    public static final String CHU_DE_DA_HET_HAN = "Chủ đề đã hết hạn. Hãy hỏi lại theo tên hoặc ngày.";
    public static final String CHUA_XAC_DINH_DUOC_NGUOI = "Chưa xác định được người cần xem. Hỏi “tôi nợ ai?” hoặc “ai nợ tôi?”.";
    public static final String CON_NO_BAN = "%s còn nợ bạn";
    public static final String BAN_CON_NO = "Bạn còn nợ %s";
    public static final String KHOAN_NAY_DA_THAY_DOI = "Khoản này đã thay đổi. Hãy xem lại danh sách.";
    public static final String DANG_XEM_KHOAN_BAN_CO = "Đang xem khoản #%s · %s. Bạn có thể nhắn “sửa thành 50k”.";
    public static final String KHONG_CON_BAO_CAO_DE = "Không còn báo cáo để mở lại.";
    public static final String KHONG_TIM_THAY_GIAO_DICH = "Không tìm thấy giao dịch trong tin được trả lời. Chưa ghi.";
    public static final String SUA_THANH = "sửa thành %s";

    // withWallet
    public static final String CAU_NAY_CHUA_XAC_DINH = "Câu này chưa xác định giao dịch đã xảy ra. Chưa ghi tiền.";
    public static final String BAN_XEM_TRUOC_DA_HET = "Bản xem trước đã hết hạn. Chưa ghi.";
    public static final String CHUA_GHI = "%s Chưa ghi.";
    public static final String SO_TEN_CHUA_KHOP_GUI = "Số tên chưa khớp. Gửi lại hóa đơn và danh sách, chưa ghi.";
    public static final String TOI_TRA_CHIA_DEU = "tôi trả %sđ chia đều tôi, %s";
    public static final String XEM_TRUOC_CHUA_GHI_NHAN = "Xem trước · %s\nChưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
    public static final String DE_KIEM_TRA_SO_DU = "Để kiểm tra số dư từng ví, nhắn “danh sách ví”. Chưa ghi.";
    public static final String HAY_GHI_RO_SO_TIEN = "Hãy ghi rõ số tiền kèm tên ví. Chưa ghi.";
    public static final String KIEM_TRA_SO_TIEN = "Kiểm tra số tiền.";
    public static final String CHUA_GHI_2 = "Chưa ghi. %s";

    // route
    public static final String DA_HUY_CHUA_GHI_THAY = "Đã hủy, chưa ghi thay đổi.";
    public static final String KHONG_CO_YEU_CAU_XOA = "Không có yêu cầu xóa khoản còn hiệu lực. Chưa xóa gì.";
    public static final String CHUA_RO_GIAO_DICH_HAY = "Chưa rõ giao dịch. Hãy xem lại chi tiết thu chi rồi chọn mã khoản.";
    public static final String DA_GIU_GIAO_DICH = "Đã giữ giao dịch.";
    public static final String KHONG_THAY_VI_TRI_NAY = "Không thấy vị trí này. Hãy mở lại chi tiết thu chi. Chưa xóa gì.";
    public static final String XOA_KHOAN = "xóa khoản #%s";
    public static final String CHUA_RO_KHOAN_CAN_XOA = "Chưa rõ khoản cần xóa. Hãy xem chi tiết thu chi rồi nhắn “xóa khoản #…”.";
    public static final String HOM = "hôm %s";
    public static final String NGAY_HOAC_CHUYEN_DA_DOI = "Ngày hoặc chuyến đã đổi. Chưa ghi khoản lặp.";
    public static final String BAN_MUON_XEM_KHOAN_NAO = "Bạn muốn xem khoản nào? Nhắn “chi tiết thu chi hôm nay” để chọn.";
    public static final String KHOAN_VUA_XEM_DA_BI = "Khoản vừa xem đã bị xóa.";
    public static final String CO_THE_NHAN_SUA_THANH = "#%s · %s · %s%s\nCó thể nhắn “sửa thành 50k” hoặc “khoản này là hôm qua”.";
    public static final String BAN_MUON_XEM_SO_NO = "Bạn muốn xem số nợ hay chênh lệch thu chi? Hỏi “tôi nợ ai?” hoặc “thu chi hôm nay”.";
    public static final String MINH_CHUA_THAY_DOI_GI = "Mình chưa thay đổi gì. Gửi lại yêu cầu rõ ràng để tiếp tục.";
    public static final String YEU_CAU_DA_HET_HAN = "Yêu cầu đã hết hạn. Chưa ghi.";
    public static final String DAY_LA_CAU_PHU_DINH = "Đây là câu phủ định hoặc chưa thực hiện. Mình chưa ghi tiền.";
    public static final String XI = "xị";
    public static final String LIT = "lít";
    public static final String LA_BAO_NHIEU_DONG_GUI = "“%s” là bao nhiêu đồng? Gửi số tiền đầy đủ như “300k” để tránh nhầm số lượng. Chưa ghi.";
    public static final String SO_TIEN_CHUA_CO_DON = "Số tiền chưa có đơn vị. Nhắn “k”, “tr”, “đ” hoặc gửi số tiền đầy đủ. Chưa ghi.";
    public static final String BAN_MUON_THU_KHOAN_CHI = "Bạn muốn thử khoản chi bao nhiêu? Ví dụ “nếu mua áo 300k thì còn bao nhiêu?”. Chưa ghi.";
    public static final String GUI_MOT_KHOAN_CAN_THU = "Gửi một khoản cần thử cho tháng này. Chưa ghi.";
    public static final String MO_PHONG_THANG_NAY_CA = 
            "Mô phỏng tháng này · cá nhân và mọi chuyến\nThu trừ chi đã ghi %s. Nếu chi %s thì còn %s. Chưa ghi chi. Không gồm số dư đầu kỳ và tiền gốc vay.";
    public static final String SO_TIEN_KHONG_HOP_LE = "Số tiền không hợp lệ. Chưa ghi.";
    public static final String HAY_GUI_RIENG_PHI_RUT = "Hãy gửi riêng phí rút tiền. Chưa ghi.";
    public static final String CHI_PHI_ATM = "chi phí ATM %s";
    public static final String RUT_TIEN_LA_CHUYEN_NOI = "Rút tiền là chuyển nội bộ. Chỉ ghi phí ATM %s? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String BAN_DAT_HAN_MUC_HAY = "Bạn đặt hạn mức hay báo số đã chi? Chưa ghi. Gửi “đã chi …” nếu đã thanh toán.";
    public static final String THU_KHAC = "Thu khác";
    public static final String THU_THUC_NHAN = "thu %s thực nhận %s";
    public static final String CHI_GHI_THUC_NHAN_HOM = "Chỉ ghi %s thực nhận %s hôm nay? Nhắn “đồng ý” hoặc “hủy”.";
    public static final String GUI_RIENG_SO_TIEN_THUC = "Gửi riêng số tiền thực nhận. Chưa ghi.";
    public static final String CHUA_GHI_HAY_NEU_TONG = "Chưa ghi. Hãy nêu tổng, số người và có tính cả bạn không.";
    public static final String GUI_TEN_KHAC_CACH_NHAU = " Gửi %s tên khác cách nhau bằng dấu phẩy để xem trước.";
    public static final String DU_TINH_TIEN_RA_PHAN = "Dự tính tiền ra %s, phần bạn %s (gồm phần lẻ), ứng hộ %s. Chưa tạo khoản phải thu hoặc chi.%s";
    public static final String MINH_CHUA_GHI_GIAO_DICH = "Mình chưa ghi giao dịch. Đây là dự định hay khoản đã thanh toán?";
    public static final String CHUA_GHI_THU_CHI_NEU = "Chưa ghi thu chi. Nếu có phí riêng, gửi “chi phí 3k”.";
    public static final String KIEM_TRA_LAI_NGAY_NOI = "Kiểm tra lại ngày, nội dung và số tiền. Chưa ghi.";
    public static final String HOM_QUA = " hôm qua";
    public static final String HOM_NAY = " hôm nay";
    public static final String KHOAN_THUONG_NHAN_HOM_QUA = "Khoản thưởng nhận hôm qua hay hôm nay? Chưa ghi.";

    // normal
    public static final String KHONG_TIM_THAY_KHOAN_NAY = "Không tìm thấy khoản này.";
    public static final String KHOAN_DA_THAY_DOI_HAY = "Khoản đã thay đổi. Hãy xem lại trước khi xóa.";
    public static final String XOA_KHOAN_NHAN_XAC_TRONG = "Xóa khoản #%s · %s? Nhắn “xác nhận xóa khoản” trong 5 phút hoặc “hủy”.";
    public static final String XAC_NHAN_XOA = "🗑️ Xác nhận xóa";
    public static final String HUY = "❌ Hủy";

    // confirm
    public static final String YEU_CAU_KHONG_CON_HIEU = "Yêu cầu không còn hiệu lực.";
    public static final String KHONG_THE_XOA_TRUC_TIEP = "Không thể xóa trực tiếp khoản đã tách hoặc hoàn.";
    public static final String DA_XOA_KHOAN = "Đã xóa khoản #%s";
    public static final String KHOAN_NAY_DA_THAY_DOI_2 = "Khoản này đã thay đổi hoặc không còn tồn tại.";

    // respond
    public static final String DAT_TEN_CHUYEN_TU_1 = "Đặt tên chuyến từ 1–100 ký tự, ví dụ “bắt đầu chuyến Đà Lạt”.";
    public static final String BAN_KHONG_CO_CHUYEN_NAY = "Bạn không có chuyến này.";
    public static final String DANG_GHI_CHO_GUI_TUNG = 
            "🧳 Đang ghi cho %s. Gửi từng khoản như “ăn sáng 35k” hoặc “50k”. Nhắn “kết thúc chuyến” khi xong.";
    public static final String BAN_CHUA_TAO_CHUYEN_NAO = "Bạn chưa tạo chuyến nào. Nhắn “bắt đầu chuyến Đà Lạt” nhé.";
    public static final String CAC_CHUYEN_GAN_DAY = "🧳 Các chuyến gần đây";
    public static final String OPEN_TRIP_MARK = "🟢 ";
    public static final String XEM_LAI_BANG_TONG_CHI = "\nXem lại bằng “tổng chi chuyến #…”";
    public static final String KHONG_CO_CHUYEN_DANG_MO = "Không có chuyến đang mở.";
    public static final String DA_KET_THUC_CHUYEN_CAC = "Đã kết thúc chuyến. Các khoản sau sẽ không vào chuyến này.\n%s";
    public static final String CHUA_RO_CHUYEN_GUI_DANH = "Chưa rõ chuyến. Gửi “danh sách chuyến” rồi chọn theo mã #.";
    public static final String BAN_CHUA_CO_CHUYEN_NAO = "Bạn chưa có chuyến nào.";
    public static final String BAN_MUON_XEM_CHUYEN_NAO = "Bạn muốn xem chuyến nào? Nhắn “danh sách chuyến” rồi “tổng chi chuyến #…” nhé.";
    public static final String CUNG_KY_THANG_TRUOC = "%s\n\nCùng kỳ tháng trước\n%s";
    public static final String RESPOND_TEXT_0_KHOAN = " · 0 khoản";
    public static final String CO_KY_CHUA_GHI_GIAO = "\nCó kỳ chưa ghi giao dịch. Chưa đủ dữ liệu để so tỷ lệ.";
    public static final String MINH_CHUA_GHI_GIAO_DICH_2 = "Mình chưa ghi giao dịch. Hỏi “thu chi hôm nay” để xem tổng nhé.";
    public static final String DAY_LA_TIEN_VAO_HAY = "Đây là tiền vào hay tiền ra? Trả lời “chi ăn sáng”, “thu” hoặc gửi +50k, -50k. Mình chưa ghi.";
    public static final String CHI_KHAC = "Chi khác";
    public static final String BAN_VUA_GHI_DAY_CO = "Bạn vừa ghi “%s” %s. Đây có phải khoản thứ hai? Nhắn “đồng ý” hoặc “hủy”. Chưa ghi thêm.";
    public static final String DA_GHI_KHOAN_THU = "💰 Đã ghi khoản thu #";
    public static final String DA_GHI_KHOAN_CHI = "💸 Đã ghi khoản chi #";
    public static final String CA_NHAN = "Cá nhân";
    public static final String VI = " · Ví %s";
    public static final String MUON_THEO_DOI_RIENG_NHAN = "\nMuốn theo dõi riêng? Nhắn “gắn khoản này vào chuyến %s”.";
    public static final String NGAY_HOAC_THANG_KHONG_HOP = "Ngày hoặc tháng không hợp lệ. Thử 15/12/2026 hoặc tháng 12/2026.";
    public static final String SO_TIEN_KHONG_HOP_LE_2 = "Số tiền không hợp lệ.";

    private ExpenseConversationMessages() {
    }
}
