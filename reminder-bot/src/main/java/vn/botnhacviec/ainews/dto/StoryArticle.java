package vn.botnhacviec.ainews.dto;

import vn.botnhacviec.ainews.constants.NewsSource;

/** Một bài thuộc một chuyện. */
public record StoryArticle(long storyId, NewsSource source, String link, String title, String excerpt, long publishedAt, long seenAt) {
}
