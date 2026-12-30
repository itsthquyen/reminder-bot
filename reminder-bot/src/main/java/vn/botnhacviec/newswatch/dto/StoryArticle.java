package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsSource;

/** Một bài thuộc một chuyện. */
public record StoryArticle(long id, long storyId, NewsSource source, String link, String title, long publishedAt, long seenAt) {
}
