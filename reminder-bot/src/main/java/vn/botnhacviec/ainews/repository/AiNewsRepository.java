package vn.botnhacviec.ainews.repository;

import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.dto.Score;
import vn.botnhacviec.ainews.dto.SourceState;
import vn.botnhacviec.ainews.dto.Story;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Bảng ai_news_source, ai_news_story và ai_news_article. Mọi mốc giờ là giây UTC. */
public interface AiNewsRepository {

    Map<String, SourceState> findStates();

    void saveState(SourceState state);

    /** Trong các đường dẫn này, những cái đã thấy rồi. */
    Set<String> findSeen(Collection<String> links);

    /** Ghi nhớ bài cũ để lần sau không coi là mới. */
    void remember(NewsSource source, NewsItem item, long now);

    long addStory(NewsTag tag, int points, String reasons, boolean push, long now);

    void addArticle(long storyId, NewsSource source, NewsItem item, long now);

    void updateStory(long storyId, Score score, boolean push, long now);

    /** Các chuyện bắt đầu từ mốc này, mới nhất trước, kèm bài. */
    List<Story> findStories(long since);

    Optional<Story> findStory(long id);

    /** summary null là AI không tóm tắt được. */
    void saveSummary(long storyId, String summary);

    Set<Long> findUnsummarised(long since, int lowestScore);

    long countSummarised(long since);

    void deleteBefore(long before);
}
