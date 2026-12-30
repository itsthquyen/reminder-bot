package vn.botnhacviec.newswatch.constants;

/** Cách đọc một nguồn. */
public enum NewsFormat {
    /** RSS hoặc Atom. */
    FEED,
    /** Sơ đồ trang: chỉ có đường dẫn và ngày, tiêu đề lấy ở chính trang bài. */
    SITEMAP,
    /** Sơ đồ tin mới dành cho máy tìm kiếm: có cả tiêu đề và giờ đăng, mới hơn RSS nhưng không có đoạn giới thiệu. */
    NEWS_SITEMAP,
    /** Danh sách liên kết trong trang HTML. */
    LINKS,
    /** Danh sách model dạng JSON của OpenRouter. */
    MODELS,
    /** Kết quả tìm của Hacker News, dạng JSON. */
    HACKER_NEWS;

    /** Bài nào cũng kèm ngày đăng, nên bài cũ hiện lại vẫn nhận ra là cũ. */
    public boolean dated() {
        return this != SITEMAP && this != LINKS;
    }
}
