package vn.botnhacviec.debt.constants;

/** Câu trả lời của DebtController. Chỗ %s được điền bằng formatted(). */
public final class DebtApiMessages {

    // create
    public static final String NHAP_SO_TIEN_NGUYEN_DUONG = "Nhập số tiền nguyên dương bằng đồng.";
    public static final String KHONG_TIM_THAY_TAI_KHOAN = "Không tìm thấy tài khoản.";

    // events
    public static final String KHONG_CO_KHOAN_NO_NAY = "Không có khoản nợ này.";

    // undo
    public static final String THIEU_PHIEN_BAN_SO_DU = "Thiếu phiên bản số dư.";

    // pay
    public static final String KIEM_TRA_SO_TIEN = "Kiểm tra số tiền trả.";

    private DebtApiMessages() {
    }
}
