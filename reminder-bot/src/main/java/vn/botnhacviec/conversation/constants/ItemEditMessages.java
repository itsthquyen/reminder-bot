package vn.botnhacviec.conversation.constants;

/** Câu trả lời của ItemEditService. Chỗ %s được điền bằng formatted(). */
public final class ItemEditMessages {

    // handle
    public static final String DA_HUY_SUA_NOI_DUNG = "Đã hủy sửa, nội dung vẫn giữ nguyên.";
    public static final String DA_HUY_YEU_CAU_XOA = "Đã hủy yêu cầu xóa. Mục này vẫn được giữ nguyên.";
    public static final String CHUA_THAY_DOI_GI_HAY = "Chưa thay đổi gì. Hãy gửi lại yêu cầu khi bạn chắc chắn.";
    public static final String CHUA_SUA_GI_HAY_GUI = "Chưa sửa gì. Hãy gửi nội dung mới hoặc nhắn “hủy”.";
    public static final String CHUA_THAY_DOI_GI_HAY_2 = "Chưa thay đổi gì. Hãy chọn từng mục bằng mã # để tránh nhầm.";
    public static final String CHUA_RO_VI_TRI_HAY = "Chưa rõ vị trí. Hãy dùng “cái thứ hai” hoặc mã # trong danh sách.";
    public static final String KHONG_CO_VI_TRI_NAY = "Không có vị trí này trong danh sách vừa xem. Chưa thay đổi gì.";
    public static final String DA_DUNG_YEU_CAU_XOA = "Đã dừng yêu cầu xóa. Hãy chọn lại mục cần sửa.";
    public static final String THANH = " thành %s";
    public static final String SUA = "sửa #%s%s";
    public static final String MUC_VUA_XEM_KHAC_LOAI = "Mục vừa xem khác loại bạn muốn xóa. Mình chưa xóa gì.";
    public static final String DOI_SANG_THU = "đổi sang thứ %s %sh";
    public static final String KHAC_LOAI_MUC_VUA_XEM = "Khác loại mục vừa xem. Chưa sửa gì.";
    public static final String KHONG_TIM_THAY_GHI_CHU = "Không tìm thấy ghi chú #%s của bạn.";
    public static final String BAN_CO_CA_GHI_CHU = 
            "Bạn có cả ghi chú và giao dịch #%s. Gửi “sửa khoản #%s thành …” hoặc “sửa ghi chú #%s thành …”. Chưa sửa.";
    public static final String MUC_NAY_KHONG_PHAI_ANH = "Mục này không phải ảnh. Chưa sửa.";
    public static final String GHI_CHU_DA_THAY_DOI = "Ghi chú đã thay đổi hoặc nội dung quá dài. Chưa sửa.";
    public static final String CHU_THICH_ANH = "chú thích ảnh #";
    public static final String GHI_CHU = "ghi chú #";
    public static final String DA_SUA = "Đã sửa %s%s.";
    public static final String HAY_GHI_GIO_CU_THE = "Hãy ghi giờ cụ thể, ví dụ “riêng mai 9h”.";
    public static final String DA_DOI_RIENG_LAN_NHAC = "Đã đổi riêng lần nhắc này. Những ngày sau giữ nguyên giờ cũ.";
    public static final String CHI_DOI_DUOC_LAN_LAP = "Chỉ đổi được lần lặp sắp tới trong cùng ngày.";
    public static final String BAN_CHON_MOT_MA_TRONG = "Bạn chọn một mã # trong danh sách trước nhé.";
    public static final String CHUA_XOA_NHAN_DUNG_XAC = "Chưa xóa. Nhắn đúng “xác nhận xóa” để tiếp tục hoặc “hủy” để giữ nguyên.";
    public static final String MINH_CHUA_BIET_BAN_MUON = 
            "Mình chưa biết bạn muốn xóa mục nào. Hãy tìm lại ghi chú hoặc xem /ghichu rồi nhắn “xóa đi”.";
    public static final String MINH_CHUA_BIET_BAN_MUON_2 = 
            "Mình chưa biết bạn muốn sửa mục nào. Hãy tìm lại ghi chú hoặc xem /list để sửa lịch bằng /sua.";
    public static final String MA_NAY_KHONG_NAM_TRONG = "Mã này không nằm trong kết quả vừa xem. Bạn tìm lại đúng ghi chú nhé.";
    public static final String BAN_MUON_SUA_GHI_CHU = "Bạn muốn sửa ghi chú nào? Gửi mã %s hoặc nhắn “hủy”.";
    public static final String BAN_MUON_DOI_LICH_VUA = "Bạn muốn đổi lịch vừa tạo sang lúc nào?";
    public static final String BAN_MUON_SUA_GHI_CHU_2 = "Bạn muốn sửa ghi chú #%s thành gì? Gửi giá trị mới hoặc cả câu.";
    public static final String NHAN_HUY_DE_GIU_NGUYEN = "%s Nhắn “hủy” để giữ nguyên.";
    public static final String MUC_NAY_DA_THAY_DOI = "Mục này đã thay đổi. Hãy xem lại trước khi sửa.";
    public static final String GHI_CHU_NAY_KHONG_CON = "Ghi chú này không còn tồn tại. Mình chưa thay đổi gì.";
    public static final String NOI_DUNG_QUA_DAI_BAN = "Nội dung quá dài. Bạn gửi lại câu ngắn hơn nhé.";
    public static final String GHI_CHU_DA_THAY_DOI_2 = "Ghi chú đã thay đổi hoặc không còn ở đây. Hãy tìm lại trước khi sửa.";
    public static final String DA_SUA_2 = "✏️ Đã sửa %s%s.";

    // selectItem
    public static final String LICH_NAY_KHONG_CON_CHO = "Lịch này không còn chờ nhắc.";
    public static final String BAN_MUON_SUA_LICH_THE = "Bạn muốn sửa lịch #%s thế nào? Gửi giờ mới, nội dung mới hoặc cả hai.";
    public static final String GHI_CHU_NAY_KHONG_CON_2 = "Ghi chú này không còn tồn tại.";
    public static final String GUI_CHU_THICH_MOI_CHO = "Gửi chú thích mới cho ảnh #%s.";
    public static final String NHAN_HUY_DE_GIU_NGUYEN_2 = "%s\nNhắn “hủy” để giữ nguyên.";

    // changeTime
    public static final String LICH_NAY_KHONG_CON_CHO_2 = "Lịch này không còn chờ nhắc. Bạn xem lại /list nhé.";
    public static final String BAN_GUI_LAI_NOI_DUNG = "Bạn gửi lại nội dung ngắn hơn kèm thời gian mới nhé.";
    public static final String LICH_DA_THAY_DOI_HOAC = "Lịch đã thay đổi hoặc không còn chờ nhắc. Hãy xem lại /list.";
    public static final String DA_SUA_LICH = "✏️ Đã sửa lịch %s\n⏰ %s%s";

    private ItemEditMessages() {
    }
}
