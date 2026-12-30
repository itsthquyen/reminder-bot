package vn.botnhacviec.bankfeed.constants;

public enum FeedEventState {
    PENDING, DONE, SKIPPED,
    /** Tiền chỉ chuyển chỗ: giữa hai tài khoản của mình, rút tiền mặt, gửi tiết kiệm. Không tính là chi. */
    MOVED
}
