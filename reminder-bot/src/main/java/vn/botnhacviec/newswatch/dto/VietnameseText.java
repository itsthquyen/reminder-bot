package vn.botnhacviec.newswatch.dto;

/** Tiêu đề và tóm tắt tiếng Việt của một chuyện. null là không có phần đó. */
public record VietnameseText(String title, String summary) {

    public static final VietnameseText NONE = new VietnameseText(null, null);
}
