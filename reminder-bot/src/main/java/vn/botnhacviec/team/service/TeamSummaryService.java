package vn.botnhacviec.team.service;

/** Việc định kỳ của chế độ nhóm: báo trễ hạn, tổng kết tuần (tối Chủ nhật). Chạy mỗi phút. */
public interface TeamSummaryService {

    void run();

    /** Báo một lần cho mỗi việc vừa quá hạn: vào nhóm + nhắn riêng người được giao. */
    int notifyOverdue();

    /** Tối Chủ nhật từ 20:00 (giờ của nhóm): gửi tổng kết tuần, mỗi tuần một lần. */
    int weeklySummaries();
}
