package vn.botnhacviec.expense.constants;

/** Câu trả lời của ExpenseBatchService. Chỗ %s được điền bằng formatted(). */
public final class ExpenseBatchMessages {

    // preview
    public static final String DA_HUY_CHUA_GHI_KHOAN = "Đã hủy, chưa ghi khoản nào.";
    public static final String MOI_LAN_TOI_DA_20 = "Mỗi lần tối đa 20 khoản. Mình chưa ghi khoản nào.";
    public static final String CA_NHAN = "Cá nhân";
    public static final String CHUYEN = "Chuyến #%s";
    public static final String XEM_TRUOC_TUNG_SO_TIEN = "📋 Xem trước từng số tiền · %s";
    public static final String AN_1 = "ăn $1";
    public static final String THU_KHAC = "Thu khác";
    public static final String CHI_KHAC = "Chi khác";
    public static final String CO_THE_TRUNG = " ⚠️ Có thể trùng";
    public static final String DANH_SACH_QUA_DAI_BAN = "Danh sách quá dài. Bạn chia nhỏ nhé, chưa ghi khoản nào.";
    public static final String TONG_CHI = "\nTổng chi ";
    public static final String TONG_THU = "\nTổng thu ";

    // media
    public static final String KIEM_TRA_TRUOC_KHI_LUU = "Kiểm tra trước khi lưu · %s";
    public static final String TONG_CHI_2 = " · Tổng chi ";

    // change
    public static final String KHONG_CO_DONG_NAY_TRONG = "Không có dòng này trong bản nháp.";
    public static final String SO_TIEN_KHONG_HOP_LE = "Số tiền không hợp lệ.";
    public static final String DA_BO_HET_CAC_DONG = "Đã bỏ hết các dòng, chưa ghi khoản nào.";

    // add
    public static final String CHUA_THEM_DUOC_DONG_NAY = "Chưa thêm được dòng này. Bạn gửi lại cả danh sách nhé.";

    // editDraft
    public static final String VI_DU_SUA_DONG_2 = "Ví dụ “sửa dòng 2 thành 30k”.";

    // render
    public static final String DA_SUA_BAN_NHAP = "Đã sửa bản nháp · %s";

    // showDraft
    public static final String VI = "\nVí #";
    public static final String DA_CO_KHOAN_CUNG_NGAY = "\n⚠️ Đã có khoản cùng ngày, cùng số tiền và cùng loại.";
    public static final String CHI_LUU_KHOAN_MOI = "Chỉ lưu %s khoản mới";
    public static final String LUU_CA_KHOAN = "Lưu cả %s khoản";
    public static final String HUY = "❌ Hủy";
    public static final String CHUA_GHI_SO_CO_THE = "%s\nChưa ghi sổ. Có thể nhắn “sửa dòng %s thành 30k”. Chọn trong 5 phút nhé.";

    // unclear
    public static final String MINH_CHUA_HIEU_KHOAN_THU = 
            "Mình chưa hiểu khoản thứ %s. Chưa ghi khoản nào. Bạn gửi lại mỗi dòng một khoản, ví dụ “ăn trưa 16/12 50k”.";

    // approval
    public static final String CO_KHOAN_THE_TRUNG_BAN = "Có khoản có thể trùng. Bạn bấm nút trong bản xem trước để chọn lưu. Chưa ghi.";

    // confirm
    public static final String YEU_CAU_DA_HET_HAN = "Yêu cầu đã hết hạn hoặc đã được xử lý.";
    public static final String CHUYEN_DA_THAY_DOI_CHUA = "Chuyến đã thay đổi. Chưa ghi khoản nào.";
    public static final String VI_DA_THAY_DOI_CHUA = "Ví đã thay đổi. Chưa ghi.";
    public static final String PHAT_HIEN_THEM_KHOAN_CO = "Phát hiện thêm khoản có thể trùng. Chưa ghi, bạn gửi lại để kiểm tra nhé.";
    public static final String DA_GHI_KHOAN = "Đã ghi %s khoản%s%s%s";

    public static final String GUESSED = " ❓ mình đoán là khoản chi";

    private ExpenseBatchMessages() {
    }
}
