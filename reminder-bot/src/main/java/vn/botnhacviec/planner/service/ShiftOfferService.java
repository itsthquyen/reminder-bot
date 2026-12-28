package vn.botnhacviec.planner.service;

/** Giữ chỗ ca trực cho người đứng đầu hàng chờ, hết hạn thì mời người kế tiếp. */
public interface ShiftOfferService {

    /** Chuyển lượt các lời mời đã hết hạn và báo vào nhóm. */
    void advanceDue();
}
