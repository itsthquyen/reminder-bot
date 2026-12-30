package vn.botnhacviec.watch.service;

/**
 * Báo ra ngoài là bot còn chạy. Dịch vụ giám sát không nhận được nhịp thì gửi email cho chủ bot,
 * nên báo được cả khi máy chủ mất hẳn. Không gửi kèm dữ liệu nào của người dùng.
 */
public interface HeartbeatService {

    /** Database đọc được và các kênh chat liên lạc được. */
    boolean healthy();

    /** Có bản sao lưu đã thử khôi phục trong khoảng một ngày. */
    boolean backedUp();

    /** Gửi cả hai nhịp. Chưa đặt đường dẫn thì không làm gì. */
    void beat();
}
