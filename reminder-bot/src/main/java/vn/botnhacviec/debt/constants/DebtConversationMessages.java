package vn.botnhacviec.debt.constants;

/** Câu trả lời của DebtConversationService. Chỗ %s được điền bằng formatted(). */
public final class DebtConversationMessages {

    // incoming
    public static final String TRUNG_TEN_TRONG_SO_PHAI = "Trùng tên trong sổ phải thu. Hãy chọn đúng mã trên web.";
    public static final String CHUA_CO_KHOAN_PHAI_THU = "Chưa có khoản phải thu từ %s.";
    public static final String CHUA_GHI_DUNG_AI_NO = "Chưa ghi. Dùng “ai nợ tôi?” để xem các khoản phải thu.";
    public static final String CHUA_GHI_VI_DU_NAM = "Chưa ghi. Ví dụ “Nam nợ tôi 500k” hoặc “Nam trả tôi 100k”.";
    public static final String CHUA_THAY_TRONG_SO_PHAI = "Chưa thấy %s trong sổ phải thu. Mình chưa cộng vào thu nhập hoặc thay đổi số nợ.";
    public static final String TEN_GAN_GIONG_NGUOI_TRONG = "Tên gần giống người trong sổ. Hãy dùng đúng tên đã lưu.";
    public static final String DA_GHI_KHOAN_PHAI_THU = "Đã ghi khoản phải thu. %s còn nợ bạn %s.";
    public static final String VUOT_KHOAN_PHAI_THU_CHUA = "Vượt khoản phải thu %s. Chưa ghi.";

    // balance
    public static final String DA_TRA_HET_NO_BAN = "%s đã trả hết nợ bạn.";
    public static final String CON_NO_BAN = "%s còn nợ bạn %s.";

    // paymentReport
    public static final String HAY_CHON_MOT_KY_BAO = "Hãy chọn một kỳ báo cáo công nợ.";
    public static final String KIEM_TRA_LAI_KY_BAO = "Kiểm tra lại kỳ báo cáo công nợ.";
    public static final String DA_THU_HOI_NO = "Đã thu hồi nợ ";
    public static final String DA_TRA_NO_GOC = "Đã trả nợ gốc ";
    public static final String TOAN_KY = "toàn kỳ";
    public static final String TONG_DA_TINH_DU = "\n… Tổng đã tính đủ.";

    // handle
    public static final String CHUA_GHI_TACH_TIEN_GOC = "Chưa ghi. Tách tiền gốc và tiền lãi, ví dụ “đã trả Nam 500k” và “chi tiền lãi 50k”.";
    public static final String CHUA_GHI_CHI_GUI_TIEN = 
            "Chưa ghi. Chỉ gửi tiền gốc đã giao hoặc nhận, ví dụ “đã trả Nam 500k” hoặc “Nam trả tôi 500k”.";
    public static final String CHUA_XAC_DINH_DUOC_KHOAN = "Chưa xác định được khoản phải thu. Hỏi “ai nợ tôi?” để kiểm tra.";
    public static final String VUA_TRA_BAN_BAO_NHIEU = "%s vừa trả bạn bao nhiêu? Hiện còn %s. Chưa ghi.";
    public static final String CHUA_GHI_GUI_SO_TIEN = "Chưa ghi. Gửi số tiền kèm đơn vị như 500k hoặc 2tr.";
    public static final String CHUA_GHI_GUI_SO_DU = "Chưa ghi. Gửi số dư hiện tại hoặc ghi rõ ngày vay, ngày trả.";
    public static final String NGAY_GIAO_DICH = "%s\nNgày giao dịch %s";
    public static final String DA_TRA_THEM = "đã trả thêm %s";

    // handleTurn
    public static final String SO_DU_DA_DOI_HAY = "Số dư đã đổi. Hãy kiểm tra lại.";
    public static final String SO_TIEN_TRA_KHONG_PHU = "Số tiền trả không phù hợp. %s";
    public static final String BAN_VUA_TRA_BAO_NHIEU = "Bạn vừa trả %s bao nhiêu? Hiện còn nợ %s. Chưa ghi.";
    public static final String CO_NHIEU_TEN_GAN_GIONG = "Có nhiều tên gần giống nhau. Hãy kiểm tra đúng người trên web.";
    public static final String CONG_NO_PHAI_TRA = "Công nợ · Phải trả ";
    public static final String PHAI_THU = " · Phải thu ";
    public static final String NGUOI_NO_BAN = "\nNgười nợ bạn";
    public static final String BAN_DANG_NO = "\nBạn đang nợ";
    public static final String TONG_DA_TINH_DU_MO = "%s\n… Tổng đã tính đủ. Mở sổ nợ trên web để xem thêm.";
    public static final String HAI_CHIEU_DUOC_THEO_DOI = "%s\nHai chiều được theo dõi riêng.";
    public static final String KHONG_CON_KHOAN_NAO_KHAC = "Không còn khoản nào khác ở chiều này.";
    public static final String CAC_KHOAN_KHAC = "Các khoản khác\n%s";
    public static final String SO_DU_DA_THAY_DOI = "Số dư đã thay đổi. Hãy xem lại.";
    public static final String NHAN_LAI_HAY_CHO_VAY = "“nhận lại” hay “cho vay thêm”";
    public static final String TRA_THEM_HAY_VAY = "“trả thêm” hay “vay thêm”";
    public static final String VOI_LA_CHUA_GHI = "Với %s, %s là %s? Chưa ghi.";
    public static final String GUI_TEN_CU_THE_VI = "Gửi tên cụ thể, ví dụ “lịch sử nợ Séc”.";
    public static final String SO_DU_DAU = "Số dư đầu";
    public static final String UNG_HO = "Ứng hộ";
    public static final String HOAN_TAC_UNG_HO = "Hoàn tác ứng hộ";
    public static final String THU_HOI = "Thu hồi";
    public static final String TRA_NO = "Trả nợ";
    public static final String CHO_VAY_THEM = "Cho vay thêm";
    public static final String VAY_THEM = "Vay thêm";
    public static final String HOAN_TAC = "Hoàn tác";
    public static final String SUA_LAN_TRA = "Sửa lần trả";
    public static final String GHI_SO_DU = "Ghi số dư";
    public static final String SO_DU_DA_THAY_DOI_2 = "Số dư đã thay đổi. Hãy kiểm tra lại.";
    public static final String KHONG_CO_LAN_TRA_GAN = "Không có lần trả gần nhất để hoàn tác.";
    public static final String SAU_XAC_NHAN_CON = "%s Sau xác nhận còn %s.";
    public static final String DAY_LA_TIEN_NGUOI_KHAC = "Đây là tiền người khác trả bạn. Mình chưa ghi vào sổ nợ hoặc thu nhập.";
    public static final String BAN_DA_TRA_CHO_AI = "Bạn đã trả %s cho ai? Gửi đúng tên trong sổ nợ.";
    public static final String CO_NHIEU_NGUOI_TRUNG_TEN = "Có nhiều người trùng tên. Chưa ghi, hãy chọn đúng khoản trong sổ nợ trên web.";
    public static final String KHONG_TIM_THAY_KHOAN_NO = 
            "Không tìm thấy khoản nợ phù hợp. Nếu là chi thông thường, gửi “chi …” kèm số tiền. Chưa ghi.";
    public static final String TEN_GAN_GIONG_NGUOI_TRONG_2 = "Tên gần giống người trong sổ. Gửi đúng tên có dấu để tránh nhầm.";
    public static final String DA_CAP_NHAT_SO_NO = "Đã cập nhật sổ nợ. %s";
    public static final String BAN_DA_TRA_HAY_MUON = "Bạn đã trả %s %s hay muốn đặt lịch? Nếu đã trả, nhắn “đã trả rồi”. Chưa ghi.";
    public static final String CHUA_GHI_SO_TIEN_VUOT = "Chưa ghi. %s Số tiền vượt %s.";

    // preview
    public static final String TRA_HET_NO = "trả hết nợ %s %s";
    public static final String TRA = "trả %s %s";
    public static final String VAY_THEM_2 = "vay thêm %s %s";
    public static final String HOAN_TAC_LAN_TRA = "hoàn tác lần trả %s";
    public static final String SUA_LAN_TRA_THANH = "sửa lần trả %s thành %s";
    public static final String DOI_SO_DU_NO_THANH = "đổi số dư nợ %s thành %s";
    public static final String NHAN_LAI_TU = "nhận lại %s từ %s";
    public static final String CHO_VAY_THEM_2 = "cho %s vay thêm %s";
    public static final String HOAN_TAC_LAN_THU_HOI = "hoàn tác lần thu hồi từ %s";
    public static final String SUA_KHOAN_THU_HOI_TU = "sửa khoản thu hồi từ %s thành %s";
    public static final String DAT_KHOAN_PHAI_THU_TU = "đặt khoản phải thu từ %s thành %s";
    public static final String XAC_NHAN_HIEN_CON_CHUA = "Xác nhận %s? Hiện còn %s%s. Chưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";

    // apply
    public static final String DA_CAP_NHAT_KHOAN_PHAI = "Đã cập nhật khoản phải thu. %s\nXem “lịch sử phải thu %s”.";
    public static final String DA_TRA = "Đã trả %s %s. ";
    public static final String DA_CAP_NHAT_SO_NO_2 = "Đã cập nhật sổ nợ. ";
    public static final String NHAN_HOAN_TAC_HOAC_LICH = "\nNhắn “hoàn tác” hoặc “lịch sử nợ %s”.";

    // balance
    public static final String DA_TRA_HET_NO = "Đã trả hết nợ %s.";
    public static final String BAN_CON_NO = "Bạn còn nợ %s %s.";

    // report
    public static final String BAN_CHUA_GHI_KHOAN_PHAI = "Bạn chưa ghi khoản phải thu nào.";
    public static final String BAN_CHUA_GHI_KHOAN_NO = "Bạn chưa ghi khoản nợ nào.";
    public static final String NGUOI_DANG_NO_BAN = "Người đang nợ bạn";
    public static final String SO_NO = "Sổ nợ";
    public static final String TONG_PHAI_THU = "\nTổng phải thu ";
    public static final String TONG_NO = "\nTổng nợ ";

    private DebtConversationMessages() {
    }

    // handleTurn
    public static final String NHAM_TRA = "nham tra ";
}
