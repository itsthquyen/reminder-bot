package vn.botnhacviec.ainews.dto;

import vn.botnhacviec.ainews.constants.NewsTag;

import java.util.List;

/** Một chuyện và các bài đưa chuyện đó, bài thấy trước đứng trước. */
public record Story(long id, NewsTag tag, int score, String reasons, boolean push, long firstAt, String summary, List<StoryArticle> articles) {

    public StoryArticle lead() {
        return articles.getFirst();
    }

    public long sources() {
        return articles.stream().map(StoryArticle::source).distinct().count();
    }
}
