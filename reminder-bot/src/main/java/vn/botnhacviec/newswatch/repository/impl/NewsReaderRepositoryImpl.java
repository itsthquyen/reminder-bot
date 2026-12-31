package vn.botnhacviec.newswatch.repository.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.dto.Reader;
import vn.botnhacviec.newswatch.repository.NewsReaderRepository;
import vn.botnhacviec.common.service.CryptoService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class NewsReaderRepositoryImpl implements NewsReaderRepository {

    private static final String SELECT = "select user_id,topic,enabled,everything,at_night,incidents,words_enc,since,digest_slot from news_reader";
    private static final String FIND = SELECT + " where user_id=?";
    private static final String FIND_ENABLED = SELECT + " where enabled=true order by user_id,topic";
    /** Hàng đang tắt thì quên bản gom đã gửi, để bật lại là có ngay bản đầu tiên. */
    private static final String UPDATE = "update news_reader set enabled=?,everything=?,at_night=?,incidents=?,words_enc=?,since=?,"
            + "digest_slot=case when enabled then digest_slot end where user_id=? and topic=?";
    private static final String INSERT = "insert into news_reader(enabled,everything,at_night,incidents,words_enc,since,user_id,topic) values(?,?,?,?,?,?,?,?)";
    private static final String CLAIM_DIGEST = "update news_reader set digest_slot=? where user_id=? and (digest_slot is null or digest_slot<>?)";
    private static final String RELEASE_DIGEST = "update news_reader set digest_slot=? where user_id=?";
    private static final String COUNT_STORY = "select count(*) from news_sent where user_id=? and story_id=?";
    private static final String CLAIM = "insert into news_sent(user_id,story_id,way,sent_at) values(?,?,?,?)";
    private static final String RAISE = "update news_sent set way='" + NewsWatchConstants.NOW + "',sent_at=? where user_id=? and story_id=? and way='"
            + NewsWatchConstants.DIGEST + "'";
    private static final String FIND_DIGESTED = "select story_id,sent_at from news_sent where user_id=? and way='" + NewsWatchConstants.DIGEST + "'";
    private static final String RELEASE = "delete from news_sent where user_id=? and story_id=?";
    private static final String FIND_SENT = "select story_id from news_sent where user_id=?";
    private static final String FIND_SENT_SINCE = "select story_id from news_sent where user_id=? and way=? and sent_at>=?";
    private static final String COUNT_SENT =
            "select count(*) from news_sent n join news_story s on s.id=n.story_id where n.user_id=? and s.topic=? and n.way=? and n.sent_at>=?";
    private static final String LAST_PUSHED = "select story_id,way from news_sent where user_id=? and way in ('" + NewsWatchConstants.NOW + "','"
            + NewsWatchConstants.WORD + "') order by sent_at desc,story_id desc";
    private static final String ADD_LESS = "update news_less set times=times+1 where user_id=? and topic=? and tag=?";
    private static final String INSERT_LESS = "insert into news_less(user_id,topic,tag,times) values(?,?,?,1)";
    private static final String COUNT_LESS = "select times from news_less where user_id=? and topic=? and tag=?";
    private static final String FIND_MUTED = "select tag from news_less where user_id=? and topic=? and times>=?";
    private static final String CLEAR_LESS = "delete from news_less where user_id=? and topic=?";
    private static final String SEPARATOR = "\n";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final RowMapper<Reader> row;

    public NewsReaderRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
        this.row = (rs, i) -> new Reader(rs.getLong(1), NewsTopic.valueOf(rs.getString(2)), rs.getBoolean(3), rs.getBoolean(4), rs.getBoolean(5),
                rs.getBoolean(6), rs.getString(7) == null ? List.of() : List.of(crypto.decryptText(rs.getString(7)).split(SEPARATOR)), rs.getLong(8),
                rs.getString(9));
    }

    @Override
    public List<Reader> find(long userId) {
        return db.query(FIND, row, userId);
    }

    @Override
    public List<Reader> findEnabled() {
        return db.query(FIND_ENABLED, row);
    }

    @Override
    public void save(Reader r) {
        String words = r.words().isEmpty() ? null : crypto.encryptText(String.join(SEPARATOR, r.words()));
        Object[] values = {r.enabled(), r.everything(), r.atNight(), r.incidents(), words, r.since(), r.userId(), r.topic().name()};
        if (db.update(UPDATE, values) == 0) db.update(INSERT, values);
    }

    @Override
    public boolean claimDigest(long userId, String slot) {
        return db.update(CLAIM_DIGEST, slot, userId, slot) > 0;
    }

    @Override
    public void releaseDigest(long userId, String before) {
        db.update(RELEASE_DIGEST, before, userId);
    }

    @Override
    public boolean claim(long userId, long storyId, String way, long now) {
        if (db.queryForObject(COUNT_STORY, Integer.class, userId, storyId) > 0) return false;
        try {
            return db.update(CLAIM, userId, storyId, way, now) == 1;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean raise(long userId, long storyId, long now) {
        return db.update(RAISE, now, userId, storyId) == 1;
    }

    @Override
    public Map<Long, Long> findDigested(long userId) {
        Map<Long, Long> out = new HashMap<>();
        db.query(FIND_DIGESTED, rs -> {
            out.put(rs.getLong(1), rs.getLong(2));
        }, userId);
        return out;
    }

    @Override
    public void release(long userId, long storyId) {
        db.update(RELEASE, userId, storyId);
    }

    @Override
    public Set<Long> findSent(long userId) {
        return new HashSet<>(db.queryForList(FIND_SENT, Long.class, userId));
    }

    @Override
    public Set<Long> findSent(long userId, String way, long since) {
        return new HashSet<>(db.queryForList(FIND_SENT_SINCE, Long.class, userId, way, since));
    }

    @Override
    public int countSent(long userId, NewsTopic topic, String way, long since) {
        return db.queryForObject(COUNT_SENT, Integer.class, userId, topic.name(), way, since);
    }

    @Override
    public Optional<Map.Entry<Long, String>> findLastPushed(long userId) {
        return db.query(LAST_PUSHED, (rs, i) -> Map.entry(rs.getLong(1), rs.getString(2)), userId).stream().findFirst();
    }

    @Override
    public int addLess(long userId, NewsTopic topic, NewsTag tag) {
        if (db.update(ADD_LESS, userId, topic.name(), tag.name()) == 0) db.update(INSERT_LESS, userId, topic.name(), tag.name());
        return db.queryForObject(COUNT_LESS, Integer.class, userId, topic.name(), tag.name());
    }

    @Override
    public Set<NewsTag> findMuted(long userId, NewsTopic topic, int times) {
        return db.queryForList(FIND_MUTED, String.class, userId, topic.name(), times).stream().map(NewsTag::valueOf).collect(Collectors.toSet());
    }

    @Override
    public void clearLess(long userId, NewsTopic topic) {
        db.update(CLEAR_LESS, userId, topic.name());
    }
}
