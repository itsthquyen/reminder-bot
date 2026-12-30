package vn.botnhacviec.ainews.constants;

/** Cách đọc một nguồn. */
public enum NewsFormat {
    /** RSS hoặc Atom. */
    FEED,
    /** Sơ đồ trang: chỉ có đường dẫn và ngày, tiêu đề lấy ở chính trang bài. */
    SITEMAP,
    /** Danh sách liên kết trong trang HTML. */
    LINKS,
    /** Danh sách model dạng JSON của OpenRouter. */
    MODELS,
    /** Kết quả tìm của Hacker News, dạng JSON. */
    HACKER_NEWS
}
