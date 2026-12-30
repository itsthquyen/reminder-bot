package vn.botnhacviec.ainews.service;

import java.util.List;

/** Trông chừng chính các nguồn tin, để không tưởng nhầm nguồn hỏng là không có tin. */
public interface SourceWatchService {

    /** Báo chủ bot nguồn hỏng quá một ngày hoặc im quá lâu, mỗi đợt một lần. */
    void warnOwner();

    /** Tên các nguồn đang không đọc được. */
    List<String> broken();
}
