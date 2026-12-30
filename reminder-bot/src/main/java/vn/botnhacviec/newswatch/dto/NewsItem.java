package vn.botnhacviec.newswatch.dto;

import java.time.Instant;

/** Một bài đọc được từ nguồn. title null khi nguồn chỉ có đường dẫn; at null khi không có ngày đăng. */
public record NewsItem(String link, String title, String excerpt, Instant at) {
}
