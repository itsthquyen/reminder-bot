package vn.botnhacviec.watch.service;

/**
 * Nhịp của luồng chạy việc theo giờ. Mọi việc cách quãng chạy nối nhau trên một luồng, nên một việc kẹt là không lời nhắc nào
 * được gửi, trong khi trang web vẫn trả lời như thường.
 */
public interface SchedulerPulse {

    void beat();

    /** Luồng còn chạy. Máy không bật việc theo giờ, ví dụ bản chạy thử, thì luôn đúng. */
    boolean alive();
}
