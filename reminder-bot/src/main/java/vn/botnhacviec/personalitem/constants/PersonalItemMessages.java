package vn.botnhacviec.personalitem.constants;

/** Câu trả lời của PersonalItemService. Chỗ %s được điền bằng formatted(). */
public final class PersonalItemMessages {

    // analysis
    public static final String KHONG_DOI = "không đổi";
    public static final String TANG = "tăng ";
    public static final String GIAM = "giảm ";
    public static final String THU_CHI_TRU_SO_VOI = 
            "Thu %s · Chi %s · Thu trừ chi %s\nSo với cùng kỳ tháng trước, chi %s\nDự báo chi cuối tháng theo bình quân ngày %s\nHóa đơn chưa đóng %s\n%s";

    // localTime
    public static final String KHONG_CO_TAI_KHOAN = "Không có tài khoản.";

    // get
    public static final String KHONG_TIM_THAY_MUC = "Không tìm thấy mục #%s.";

    // schedule
    public static final String DEN_HAN_THANH_TOAN = "Đến hạn thanh toán %s";
    public static final String THOI_QUEN = "Thói quen · %s";
    public static final String SINH_NHAT = "Sinh nhật %s";
    public static final String HAN_CONG_VIEC = "Hạn công việc · ";
    public static final String HAN_TIET_KIEM = "Hạn tiết kiệm · ";
    public static final String KHONG_TAO_DUOC_LICH_HAY = "Không tạo được lịch. Hãy kiểm tra hạn mức lời nhắc.";

    // save
    public static final String LOAI_MUC_KHONG_HOP_LE = "Loại mục không hợp lệ.";
    public static final String KIEM_TRA_TEN_VA_DO = "Kiểm tra tên và độ dài nội dung.";
    public static final String KHONG_DUA_MA_BAO_MAT = "Không đưa mã bảo mật hoặc thông tin nhạy cảm vào tên.";
    public static final String UU_TIEN_TU_1_DEN = "Ưu tiên từ 1 đến 3.";
    public static final String NHAP_SO_TIEN_DUONG_TOI = "Nhập số tiền dương tối đa 12 chữ số.";
    public static final String MUC_TIEU_THAP_HON_SO = "Mục tiêu thấp hơn số tiền đã tích lũy.";
    public static final String HOAN_TAC_THANH_TOAN_THANG = "Hoàn tác thanh toán tháng này trước khi đổi số tiền.";
    public static final String NGAY_THANH_TOAN_TU_1 = "Ngày thanh toán từ 1 đến 31.";
    public static final String GIO_NHAC_TU_0_DEN = "Giờ nhắc từ 0 đến 23.";
    public static final String NGAY_KHONG_HOP_LE = "Ngày không hợp lệ.";
    public static final String CHON_DU_AN_HOP_LE = "Chọn dự án hợp lệ.";
    public static final String HAY_MO_LAI_VIEC_TRUOC = "Hãy mở lại việc trước khi thêm mục chưa xong.";
    public static final String KHONG_DOI_DU_AN_CUA = "Không đổi dự án của việc đã tạo.";
    public static final String KHONG_THE_TAO_VONG_PHU = "Không thể tạo vòng phụ thuộc.";
    public static final String VIEC_PHU_THUOC_PHAI_CUNG = "Việc phụ thuộc phải cùng dự án.";
    public static final String CHI_CONG_VIEC_DUOC_GAN = "Chỉ công việc được gắn dự án.";
    public static final String TEN_DA_TON_TAI_CHON = "Tên đã tồn tại. Chọn mục cũ để sửa hoặc dùng tên khác.";

    // change
    public static final String DAY_KHONG_PHAI_CONG_VIEC = "Đây không phải công việc.";
    public static final String VAN_CON_MUC_KIEM_TRA = "Vẫn còn mục kiểm tra chưa xong.";
    public static final String HAY_HOAN_THANH_VIEC_PHU = "Hãy hoàn thành việc phụ thuộc trước.";
    public static final String CO_VIEC_PHU_THUOC_DA = "Có việc phụ thuộc đã bắt đầu.";
    public static final String HOA_DON_DA_THANH_TOAN = "Hóa đơn đã thanh toán hoặc không hợp lệ.";
    public static final String CHON_THOI_QUEN = "Chọn thói quen.";
    public static final String KIEM_TRA_SO_TIEN_TIET = "Kiểm tra số tiền tiết kiệm.";
    public static final String SO_DU_QUY_PHAI_NAM = "Số dư quỹ phải nằm trong giới hạn mục tiêu.";
    public static final String THAO_TAC_KHONG_HOP_LE = "Thao tác không hợp lệ.";

    // toggle
    public static final String HAY_MO_LAI_VIEC_TRUOC_2 = "Hãy mở lại việc trước khi sửa danh sách.";
    public static final String DONG_KHONG_HOP_LE = "Dòng không hợp lệ.";
    public static final String DAY_KHONG_PHAI_MUC_KIEM = "Đây không phải mục kiểm tra.";

    // remove
    public static final String CON_CONG_VIEC_HOAC_PHU = "Còn công việc con hoặc phụ thuộc. Hãy xử lý các việc đó trước.";

    private PersonalItemMessages() {
    }
}
