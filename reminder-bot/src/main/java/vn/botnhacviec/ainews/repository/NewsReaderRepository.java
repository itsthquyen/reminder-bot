package vn.botnhacviec.ainews.repository;

import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.Reader;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Bảng ai_news_reader, ai_news_sent và ai_news_less. */
public interface NewsReaderRepository {

    Optional<Reader> find(long userId);

    List<Reader> findEnabled();

    void save(Reader reader);

    /** Giành quyền gửi bản gom này. False nếu đã gửi. */
    boolean claimDigest(long userId, String slot);

    /** Giành quyền gửi chuyện này. False nếu đã gửi. */
    boolean claim(long userId, long storyId, String way, long now);

    void release(long userId, long storyId);

    Set<Long> findSent(long userId);

    int countSent(long userId, String way, long since);

    /** Chuyện được báo ngay gần nhất và cách báo: NOW hoặc WORD. */
    Optional<Map.Entry<Long, String>> findLastPushed(long userId);

    int addLess(long userId, NewsTag tag);

    Set<NewsTag> findMuted(long userId, int times);

    void clearLess(long userId);
}
