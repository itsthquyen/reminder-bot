package vn.botnhacviec.bankfeed.constants;

/** Tin giao dịch tới bot bằng đường nào. */
public enum FeedChannel {
    /** Dịch vụ đọc tài khoản rồi báo cho bot, có khóa ký. */
    SEPAY,
    /** Điện thoại của chính người dùng chuyển tin báo của ngân hàng. */
    PHONE
}
