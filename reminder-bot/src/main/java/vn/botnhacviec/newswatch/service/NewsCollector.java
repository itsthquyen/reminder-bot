package vn.botnhacviec.newswatch.service;

/** Hỏi các nguồn đã tới lượt, ghi bài mới, gộp tin trùng và chấm điểm. */
public interface NewsCollector {

    /** Trả về số bài mới. Một nguồn hỏng không ảnh hưởng nguồn khác. */
    int collect();
}
