package vn.botnhacviec.feature.service;

/** Việc một tính năng phải tự làm theo giờ: nhắc lại, báo thức, tổng kết. Được gọi mỗi vòng quét. */
public interface FeatureJob {

    /** Xử lý mọi việc đã tới giờ. Phải chịu được gọi nhiều lần và nhiều tiến trình cùng chạy. */
    void runDue();
}
