package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsSource.Tier;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;

import java.util.List;

/**
 * Một chuyện và các bài đưa chuyện đó, bài thấy trước đứng trước.
 *
 * @param breaking việc đáng kể vừa xảy ra, không phải diễn biến tiếp của việc đã nói nhiều
 * @param bigAt    lúc đủ điểm báo ngay lần đầu, null nếu chưa bao giờ đủ
 * @param titleVi  tiêu đề tiếng Việt do AI viết, null nếu chưa có
 * @param summary  tóm tắt tiếng Việt do AI viết, null nếu chưa có
 */
public record Story(long id, NewsTopic topic, NewsTag tag, int score, String reasons, boolean breaking, long firstAt, Long bigAt,
        String titleVi, String summary, List<StoryArticle> articles) {

    /** Tên các báo đã đưa, báo sớm nhất trước. Hai chuyên mục của một báo chỉ tính một. */
    public List<String> papers() {
        return articles.stream().map(StoryArticle::source).map(NewsSource::shown).distinct().toList();
    }

    public boolean inVietnamese() {
        return articles.stream().anyMatch(a -> a.source().tier() == Tier.LOCAL);
    }
}
