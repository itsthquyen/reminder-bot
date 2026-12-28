package vn.botnhacviec.conversation.constants;

/** Câu trả lời của MoneyFollowUpResolver. Chỗ %s được điền bằng formatted(). */
public final class MoneyFollowUpResolverMessages {

    // shared
    public static final String KHOAN_CUA_VAO_NGAY_MUA = "khoản của vào ngày mua chi nhận từ hôm tiền rồi được";
    public static final String LUU_GHI_DUNG_CHUAN_CHOT = 
            "lưu ghi đúng chuẩn chốt duyệt yes hết cả hai 2 vào sổ đr okla xác nhận đồng ý vâng dạ rồi được chính xác";

    // draft
    public static final String THEM_QUEN_CA_CONG_MON = "thêm quên cả cộng món khoản";
    public static final String LUU_GHI_HUY_KHONG_KO = "lưu ghi hủy huỷ không ko k khỏi đừng bỏ xóa xoá sai rồi nữa";

    // money
    public static final String ONLY = "có chỉ mỗi xem";
    public static final String KHOAN_TIEN_SO_HET_GO = "khoản tiền số hết gõ chính xác thực ra hóa hoá tăng giảm nâng hạ đơn món thêm cộng vào chi";
    public static final String GIAM_BOT_TRU_DUOC_DI = "giảm bớt trừ được đi khuyến mãi mại voucher mã tiền ra rồi";
    public static final String KHOAN_MON_TIEN_TRUOC_DAU = "khoản món tiền trước đầu tiên thứ nhất hai ba";
    public static final String BAN_MUON_SUA_KHOAN_NAO = "Bạn muốn sửa khoản nào thành %s?";
    public static final String SUA_KHOAN = "sửa khoản #%s %s";
    public static final String DANG_LA_BAN_MUON_SUA = "“%s” đang là %s. Bạn muốn sửa thành %s hay ghi thêm một khoản?";
    public static final String SUA_THANH = "Sửa thành %s";
    public static final String GHI_THEM_MOT_KHOAN = "Ghi thêm một khoản %s";
    public static final String NGAY_CHI_KHONG_HOP_LE = "Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.";
    public static final String HOM_QUA = "hôm qua";
    public static final String DA_CHUYEN_KHOAN_SANG_NGAY = "Đã chuyển %s khoản sang ngày %s: %s.";
    public static final String XOA_BO_HUY_GO_KHONG = 
            "xóa xoá bỏ hủy huỷ gỡ không tính thừa undo hoàn tác khoản món sổ khỏi ra ghi rồi tiền chi giao dịch";
    public static final String XOA_BO_HUY_KHOAN_MON = "xóa xoá bỏ hủy huỷ khoản món trước đầu tiên";
    public static final String BAN_MUON_XOA_KHOAN_NAO = "Bạn muốn xóa khoản nào?";
    public static final String XOA_KHOAN = "xóa khoản #%s";
    public static final String KHONG_MUA_LAY_KHOAN_MON = "không mua lấy khoản món tiền";
    public static final String THEM_MOT_1_CAI_LY = 
            "thêm một 1 cái ly cốc phần lần tô bát dĩa suất vé chai lon hộp gói chiếc y chang hệt mua ghi lại như";
    public static final String KHOAN_DANG_LA_DUNG_BAO = 
            "Khoản “%s” đang là %s. Đúng là bao nhiêu? Bạn gửi số tiền đúng, ví dụ “60k”, hoặc nhắn “xóa đi”. Chưa sửa.";
    public static final String TONG_CONG_BAO_NHIEU_NHIU = 
            "tổng cộng bao nhiêu nhiu nhiêu bn bnh hnay mấy hết rồi r tính xem giờ đến tới từ sáng cả ngày hôm nay bữa ni chừ tiêu chi xài đốt tốn tiền được tất";

    private MoneyFollowUpResolverMessages() {
    }
}
