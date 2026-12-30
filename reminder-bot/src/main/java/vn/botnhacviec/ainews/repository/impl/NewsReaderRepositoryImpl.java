package vn.botnhacviec.ainews.repository.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.Reader;
import vn.botnhacviec.ainews.repository.NewsReaderRepository;
import vn.botnhacviec.common.service.CryptoService;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class NewsReaderRepositoryImpl implements NewsReaderRepository {

    private static final String SELECT = "select user_id,enabled,everything,at_night,incidents,words_enc,since,digest_slot from ai_news_reader";
    private static final String FIND = SELECT + " where user_id=?";
    private static final String FIND_ENABLED = SELECT + " where enabled=true";
    private static final String UPDATE = "update ai_news_reader set enabled=?,everything=?,at_night=?,incidents=?,words_enc=?,since=? where user_id=?";
    private static final String INSERT = "insert into ai_news_reader(enabled,everything,at_night,incidents,words_enc,since,user_id) values(?,?,?,?,?,?,?)";
    private static final String CLAIM_DIGEST = "update ai_news_reader set digest_slot=? where user_id=? and (digest_slot is null or digest_slot<>?)";
    private static final String COUNT_STORY = "select count(*) from ai_news_sent where user_id=? and story_id=?";
    private static final String CLAIM = "insert into ai_news_sent(user_id,story_id,way,sent_at) values(?,?,?,?)";
    private static final String RELEASE = "delete from ai_news_sent where user_id=? and story_id=?";
    private static final String FIND_SENT = "select story_id from ai_news_sent where user_id=?";
    private static final String COUNT_SENT = "select count(*) from ai_news_sent where user_id=? and way=? and sent_at>=?";
    private static final String LAST_PUSHED =
            "select story_id,way from ai_news_sent where user_id=? and way in ('" + AiNewsConstants.NOW + "','" + AiNewsConstants.WORD
            + "') order by sent_at desc,story_id desc";
    private static final String ADD_LESS = "update ai_news_less set times=times+1 where user_id=? and tag=?";
    private static final String INSERT_LESS = "insert into ai_news_less(user_id,tag,times) values(?,?,1)";
    private static final String COUNT_LESS = "select times from ai_news_less where user_id=? and tag=?";
    private static final String FIND_MUTED = "select tag from ai_news_less where user_id=? and times>=?";
    private static final String CLEAR_LESS = "delete from ai_news_less where user_id=?";
    private static final String SEPARATOR = "\n";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final RowMapper<Reader> row;

    public NewsReaderRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
        this.row = (rs, i) -> new Reader(rs.getLong(1), rs.getBoolean(2), rs.getBoolean(3), rs.getBoolean(4), rs.getBoolean(5),
                rs.getString(6) == null ? List.of() : List.of(crypto.decryptText(rs.getString(6)).split(SEPARATOR)), rs.getLong(7), rs.getString(8));
    }

    @Override
    public Optional<Reader> find(long userId) {
        return db.query(FIND, row, userId).stream().findFirst();
    }

    @Override
    public List<Reader> findEnabled() {
        return db.query(FIND_ENABLED, row);
    }

    @Override
    public void save(Reader r) {
        String words = r.words().isEmpty() ? null : crypto.encryptText(String.join(SEPARATOR, r.words()));
        Object[] values = {r.enabled(), r.everything(), r.atNight(), r.incidents(), words, r.since(), r.userId()};
        if (db.update(UPDATE, values) == 0) db.update(INSERT, values);
    }

    @Override
    public boolean claimDigest(long userId, String slot) {
        return db.update(CLAIM_DIGEST, slot, userId, slot) == 1;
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
    public void release(long userId, long storyId) {
        db.update(RELEASE, userId, storyId);
    }

    @Override
    public Set<Long> findSent(long userId) {
        return new HashSet<>(db.queryForList(FIND_SENT, Long.class, userId));
    }

    @Override
    public int countSent(long userId, String way, long since) {
        return db.queryForObject(COUNT_SENT, Integer.class, userId, way, since);
    }

    @Override
    public Optional<Map.Entry<Long, String>> findLastPushed(long userId) {
        return db.query(LAST_PUSHED, (rs, i) -> Map.entry(rs.getLong(1), rs.getString(2)), userId).stream().findFirst();
    }

    @Override
    public int addLess(long userId, NewsTag tag) {
        if (db.update(ADD_LESS, userId, tag.name()) == 0) db.update(INSERT_LESS, userId, tag.name());
        return db.queryForObject(COUNT_LESS, Integer.class, userId, tag.name());
    }

    @Override
    public Set<NewsTag> findMuted(long userId, int times) {
        return db.queryForList(FIND_MUTED, String.class, userId, times).stream().map(NewsTag::valueOf).collect(Collectors.toSet());
    }

    @Override
    public void clearLess(long userId) {
        db.update(CLEAR_LESS, userId);
    }
}
