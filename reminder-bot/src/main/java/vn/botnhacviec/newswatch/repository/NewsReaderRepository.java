package vn.botnhacviec.newswatch.repository;

import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.Reader;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Bảng news_reader, news_sent và news_less. */
public interface NewsReaderRepository {

    /** Lựa chọn đã lưu của một người, mỗi chủ đề một dòng. */
    List<Reader> find(long userId);

    List<Reader> findEnabled();

    void save(Reader reader);

    /** Giành quyền gửi bản gom này. False nếu đã gửi. */
    boolean claimDigest(long userId, String slot);

    /** Gửi bản gom hỏng thì trả về như trước đó, để lần sau gửi lại. */
    void releaseDigest(long userId, String before);

    /** Giành quyền gửi chuyện này. False nếu đã gửi. */
    boolean claim(long userId, long storyId, String way, long now);

    /** Giành quyền báo ngay một chuyện mới chỉ nằm trong bản gom. False nếu đã báo rồi. */
    boolean raise(long userId, long storyId, long now);

    void release(long userId, long storyId);

    Set<Long> findSent(long userId);

    /** Các chuyện mới chỉ nằm trong bản gom và lúc gửi bản đó. */
    Map<Long, Long> findDigested(long userId);

    /** Các chuyện đã gửi theo cách này từ mốc này. */
    Set<Long> findSent(long userId, String way, long since);

    int countSent(long userId, NewsTopic topic, String way, long since);

    /** Chuyện được báo ngay gần nhất và cách báo: NOW hoặc WORD. */
    Optional<Map.Entry<Long, String>> findLastPushed(long userId);

    int addLess(long userId, NewsTopic topic, NewsTag tag);

    Set<NewsTag> findMuted(long userId, NewsTopic topic, int times);

    void clearLess(long userId, NewsTopic topic);
}
