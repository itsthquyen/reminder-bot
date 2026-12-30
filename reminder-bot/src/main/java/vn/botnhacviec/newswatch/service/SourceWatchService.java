package vn.botnhacviec.newswatch.service;

import vn.botnhacviec.newswatch.constants.NewsSource;

import java.util.Set;

/** Trông chừng chính các nguồn tin, để không tưởng nhầm nguồn hỏng là không có tin. */
public interface SourceWatchService {

    /** Báo chủ bot nguồn hỏng quá một ngày hoặc im quá lâu, mỗi đợt một lần. */
    void warnOwner();

    /** Các nguồn đang không đọc được. */
    Set<NewsSource> broken();
}
