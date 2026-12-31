package vn.botnhacviec.newswatch.service;

/**
 * Viết tiêu đề và tóm tắt tiếng Việt cho tin đáng gửi mà chỉ có báo nước ngoài đưa. Chạy ngay sau khi thu bài, ở luồng của phần tin nóng,
 * nên lúc gửi thì bản tiếng Việt đã có sẵn.
 */
public interface NewsSummarizer {

    /** Tắt AI, hết lượt trong tháng hoặc AI đang hỏng thì không làm gì, tin vẫn gửi với tiêu đề gốc. */
    void translateNew();
}
