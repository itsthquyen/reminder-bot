package vn.botnhacviec.newswatch.repository;

import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.dto.Score;
import vn.botnhacviec.newswatch.dto.SeenTitle;
import vn.botnhacviec.newswatch.dto.SourceState;
import vn.botnhacviec.newswatch.dto.Story;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Bảng news_source, news_story và news_article. Mọi mốc giờ là giây UTC. */
public interface NewsRepository {

    Map<String, SourceState> findStates();

    void saveState(SourceState state);

    /** Trong các đường dẫn này, những cái đã thấy rồi ở chủ đề này. */
    Set<String> findSeen(NewsTopic topic, Collection<String> links);

    /** Chỉ ghi nhớ để lần sau không coi là mới, không gửi. */
    void remember(NewsSource source, NewsItem item, long now);

    long addStory(NewsTopic topic, long now);

    void addArticle(long storyId, NewsSource source, NewsItem item, long now);

    /** Lưu điểm mới. at là lúc coi như thấy bài vừa thêm; lần đầu đủ điểm báo ngay thì ghi luôn mốc đó. */
    void updateStory(long storyId, Score score, long at);

    /** Tiêu đề các bài đã thấy từ mốc này, để so với bài mới. Bài chỉ ghi nhớ có storyId là 0. */
    List<SeenTitle> findTitles(NewsTopic topic, long since);

    /** Các chuyện có bài mới từ mốc này, kèm mọi bài. */
    List<Story> findStories(long updatedSince);

    Optional<Story> findStory(long id);

    /** Đoạn giới thiệu của một bài, rỗng nếu nguồn không có. */
    String findExcerpt(NewsTopic topic, String link);

    void saveExcerpt(NewsTopic topic, String link, String excerpt);

    /** Bản tiếng Việt do AI viết. title null là AI không viết được, từ đó không hỏi lại chuyện này nữa. */
    void saveVietnamese(long storyId, String title, String summary);

    Set<Long> findUnsummarised(long since, int lowestScore);

    long countSummarised(long since);

    /** Bỏ chuyện cũ, và bài cũ của các nguồn có ghi ngày. Nguồn không ghi ngày thì giữ, kẻo bài cũ bị coi là mới. */
    void deleteBefore(long before);
}
