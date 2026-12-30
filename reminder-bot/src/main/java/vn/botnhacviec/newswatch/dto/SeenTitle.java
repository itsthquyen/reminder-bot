package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsSource;

/** Một bài đã thấy gần đây. storyId là 0 khi chỉ ghi nhớ, không thuộc chuyện nào. */
public record SeenTitle(long storyId, NewsSource source, String title, long at) {
}
