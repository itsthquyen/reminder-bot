package vn.botnhacviec.conversation.constants;

/** Câu trả lời của GroupConversationService. Chỗ %s được điền bằng formatted(). */
public final class GroupConversationMessages {

    public static final String NUT_HET_HAN = "Nút này hết dùng được rồi.";

    // handle
    public static final String CHAO_CA_NHOM = "👋 Chào cả nhóm %s!\n\n%s";
    public static final String XEM_TIEN_DO_NHOM_TREN = "🔗 Xem tiến độ nhóm trên trình duyệt (hết hạn sau 7 ngày):\n%s";
    public static final String LENH_DUNG_KHI_NHAN_RIENG = 
            "Lệnh /%s dùng khi nhắn riêng với mình. "
                    + "Trong nhóm gõ /help để xem các lệnh nhóm.";

    // moveDeadline
    public static final String CONG_VIEC = "%s công việc";
    public static final String SAU_KHI_GIAO_VIEC_DUNG = "Sau khi giao việc, dùng /doi_han mai 15h trong 15 phút.";
    public static final String VIEC_DA_DOI_HOAC_BAN = "Việc đã đổi hoặc bạn không có quyền. Xem /tiendo.";
    public static final String DA_DOI_HAN_DEN = "Đã dời hạn #%s · %s đến %s";

    // speak
    public static final String BAN_NHAC_TEN_NGUOI_NHAN = 
            "Bạn nhắc tên người nhận bằng @ để mình giao đúng người, ví dụ “giao @Nam làm slide thứ 5 20h”. Tự nhận việc thì nhắn “giao cho mình …”. Chưa giao.";
    public static final String KHONG_THAY_VIEC_NAY_TRONG = "Không thấy việc này trong các việc đang chờ. Xem tất cả bằng /tiendo.";
    public static final String BAN_MUON_DOI_VIEC_NAO = "Bạn muốn dời việc nào? Ví dụ “dời việc 12 sang mai 15h”. Chưa đổi gì.";
    public static final String DOI_VIEC_SANG = "dời việc %%d sang %s";
    public static final String XONG_VIEC = "xong việc %d";
    public static final String HUY_VIEC = "hủy việc %d";

    // unclear
    public static final String BOT_OI = "bot ơi";
    public static final String MINH_CHUA_HIEU_NEN_DOI = 
            "Mình chưa hiểu nên chưa đổi gì. Bạn thử:\n• %s giao @Nam làm slide thứ 5 20h\n• %s tiến độ\n• %s xong việc 12\n• %s dời việc 12 sang mai 15h\nXem đủ lệnh bằng /help";

    // lines
    public static final String OPEN_TASK_MARK = "🔴 #";
    public static final String HAN = " — hạn %s";

    // pick
    public static final String KHONG_THAY_VIEC_NAY_TRONG_2 = "Không thấy việc này trong các việc đang chờ. Xem số việc bằng /tiendo. Chưa đổi gì.";
    public static final String DE_CHAC_CHAN_DUNG_VIEC = "%s\nĐể chắc chắn đúng việc, nhắn “%s %s”. Chưa đổi gì.";

    // assign
    public static final String GO_GIAO_TEN_VIEC_HAN = "Gõ: /giao @ten <việc> <hạn>, ví dụ: /giao @Nam làm slide thứ 5 20h";
    public static final String MINH_CHUA_BIET_NHO_BAN = 
            "🤔 Mình chưa biết @%s. Nhờ bạn ấy gõ một lệnh "
                        + "bất kỳ trong nhóm (vd /tiendo) hoặc nhắn /start riêng với mình, rồi giao lại nhé.";
    public static final String BAN_CHUA_GHI_NOI_DUNG = "Bạn chưa ghi nội dung việc. Ví dụ: /giao @Nam làm slide thứ 5 20h";

    // change
    public static final String GO_XONG_SO_VIEC_VD = "Gõ /xong <số việc>, vd /xong 12. Xem số bằng /tiendo";
    public static final String GO_HUYVIEC_SO_VIEC_VD = "Gõ /huyviec <số việc>, vd /huyviec 12";
    public static final String DA_HUY = "🗑️ Đã hủy #%s: %s";
    public static final String KHONG_CO_VIEC_TRONG_NHOM = "Không có việc #%s trong nhóm này. Xem bằng /tiendo";
    public static final String CHI_NGUOI_DUOC_GIAO_VIEC = "Chỉ người được giao, người giao việc hoặc trưởng nhóm mới đánh dấu xong được.";
    public static final String CHI_NGUOI_GIAO_VIEC_HOAC = "Chỉ người giao việc hoặc trưởng nhóm mới hủy được.";
    public static final String VIEC_DA_DONG_ROI = "Việc #%s đã đóng rồi.";

    private GroupConversationMessages() {
    }
}
