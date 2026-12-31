package vn.botnhacviec.newswatch.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.newswatch.constants.NewsSource;
import vn.botnhacviec.newswatch.constants.NewsTag;
import vn.botnhacviec.newswatch.constants.NewsTopic;
import vn.botnhacviec.newswatch.constants.NewsWatchConstants;
import vn.botnhacviec.newswatch.dto.NewsItem;
import vn.botnhacviec.newswatch.dto.Score;
import vn.botnhacviec.newswatch.dto.SeenTitle;
import vn.botnhacviec.newswatch.dto.SourceState;
import vn.botnhacviec.newswatch.dto.Story;
import vn.botnhacviec.newswatch.dto.StoryArticle;
import vn.botnhacviec.newswatch.repository.NewsRepository;
import vn.botnhacviec.common.utils.SessionTokens;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Repository
public class NewsRepositoryImpl implements NewsRepository {

    private static final String FIND_STATES = "select source,etag,last_modified,next_at,failures,ok_at,fresh_at,warned from news_source";
    private static final String UPDATE_STATE =
            "update news_source set etag=?,last_modified=?,next_at=?,failures=?,ok_at=?,fresh_at=?,warned=? where source=?";
    private static final String INSERT_STATE =
            "insert into news_source(etag,last_modified,next_at,failures,ok_at,fresh_at,warned,source) values(?,?,?,?,?,?,?,?)";
    private static final String FIND_LINKS = "select link from news_article where topic=? and link_hash in (%s)";
    private static final String INSERT_ARTICLE =
            "insert into news_article(topic,link_hash,story_id,source,link,title,excerpt,published_at,seen_at) values(?,?,?,?,?,?,?,?,?)";
    private static final String INSERT_STORY =
            "insert into news_story(topic,tag,score,reasons,breaking,first_at,updated_at,asked_ai) values(?,?,0,'',false,?,?,false)";
    private static final String LAST_STORY = "select max(id) from news_story";
    private static final String UPDATE_STORY = "update news_story set tag=?,score=?,reasons=?,breaking=?,updated_at=greatest(updated_at,?) where id=?";
    private static final String MARK_BIG = "update news_story set big_at=? where id=? and big_at is null";
    /** Bài chỉ ghi nhớ thì tính theo giờ đăng, vì lúc mới bật bot thấy cả loạt bài cũ cùng một lúc. */
    private static final String FIND_TITLES = "select story_id,source,title,case when story_id is null then published_at else seen_at end from news_article "
            + "where topic=? and seen_at>=? and title<>'' order by id";
    private static final String SELECT_STORY = "select id,topic,tag,score,reasons,breaking,first_at,big_at,title_vi,summary from news_story";
    private static final String FIND_STORIES = SELECT_STORY + " where updated_at>=?";
    private static final String FIND_STORY = SELECT_STORY + " where id=?";
    private static final String SELECT_ARTICLE = "select a.id,a.story_id,a.source,a.link,a.title,a.published_at,a.seen_at from news_article a";
    private static final String FIND_ARTICLES = SELECT_ARTICLE + " join news_story s on s.id=a.story_id where s.updated_at>=? order by a.id";
    private static final String FIND_ARTICLES_OF = SELECT_ARTICLE + " where a.story_id=? order by a.id";
    private static final String FIND_EXCERPT = "select excerpt from news_article where topic=? and link_hash=?";
    private static final String SAVE_EXCERPT = "update news_article set excerpt=? where topic=? and link_hash=?";
    private static final String SAVE_VIETNAMESE = "update news_story set title_vi=?,summary=?,asked_ai=true where id=?";
    private static final String FIND_UNSUMMARISED = "select id from news_story where asked_ai=false and first_at>=? and score>=?";
    private static final String COUNT_SUMMARISED = "select count(*) from news_story where asked_ai=true and first_at>=?";
    private static final String DELETE_STORIES = "delete from news_story where updated_at<?";
    private static final String DELETE_ARTICLES = "delete from news_article where seen_at<? and source=?";
    private static final int MAX_REASONS = 200;
    /** Mỗi câu hỏi cơ sở dữ liệu hỏi nhiều nhất bấy nhiêu đường dẫn. */
    private static final int LINKS_AT_ONCE = 200;

    private static final RowMapper<StoryArticle> ARTICLE = (rs, i) -> new StoryArticle(rs.getLong(1), rs.getLong(2), NewsSource.valueOf(rs.getString(3)),
            rs.getString(4), rs.getString(5), rs.getLong(6), rs.getLong(7));
    private static final RowMapper<SeenTitle> TITLE = (rs, i) -> new SeenTitle(rs.getLong(1), NewsSource.valueOf(rs.getString(2)),
            rs.getString(3), rs.getLong(4));

    private final JdbcTemplate db;

    public NewsRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Map<String, SourceState> findStates() {
        Map<String, SourceState> out = new HashMap<>();
        db.query(FIND_STATES, rs -> {
            out.put(rs.getString(1), new SourceState(rs.getString(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getInt(5), rs.getLong(6),
                    rs.getLong(7), rs.getBoolean(8)));
        });
        return out;
    }

    @Override
    public void saveState(SourceState s) {
        Object[] values = {s.etag(), s.lastModified(), s.nextAt(), s.failures(), s.okAt(), s.freshAt(), s.warned(), s.source()};
        if (db.update(UPDATE_STATE, values) == 0) db.update(INSERT_STATE, values);
    }

    @Override
    public Set<String> findSeen(NewsTopic topic, Collection<String> links) {
        Set<String> seen = new HashSet<>();
        var hashes = links.stream().map(SessionTokens::sha256).distinct().toList();
        for (int from = 0; from < hashes.size(); from += LINKS_AT_ONCE) {
            var part = hashes.subList(from, Math.min(hashes.size(), from + LINKS_AT_ONCE));
            var values = Stream.concat(Stream.of(topic.name()), part.stream()).toArray();
            seen.addAll(db.queryForList(FIND_LINKS.formatted(String.join(",", Collections.nCopies(part.size(), "?"))), String.class, values));
        }
        return seen;
    }

    @Override
    public void remember(NewsSource source, NewsItem item, long now) {
        insert(null, source, item, now);
    }

    private void insert(Long storyId, NewsSource source, NewsItem item, long now) {
        db.update(INSERT_ARTICLE, source.topic().name(), SessionTokens.sha256(item.link()), storyId, source.name(), item.link(),
                item.title() == null ? "" : item.title(), item.excerpt(), item.at() == null ? now : item.at().getEpochSecond(), now);
    }

    @Override
    public long addStory(NewsTopic topic, long now) {
        db.update(INSERT_STORY, topic.name(), NewsTag.OTHER.name(), now, now);
        return db.queryForObject(LAST_STORY, Long.class);
    }

    @Override
    public void addArticle(long storyId, NewsSource source, NewsItem item, long now) {
        insert(storyId, source, item, now);
    }

    @Override
    public void updateStory(long storyId, Score score, long at) {
        String reasons = score.reasons().length() <= MAX_REASONS ? score.reasons() : score.reasons().substring(0, MAX_REASONS);
        db.update(UPDATE_STORY, score.tag().name(), score.points(), reasons, score.breaking(), at, storyId);
        if (score.points() >= NewsWatchConstants.BIG) db.update(MARK_BIG, at, storyId);
    }

    @Override
    public List<SeenTitle> findTitles(NewsTopic topic, long since) {
        return db.query(FIND_TITLES, TITLE, topic.name(), since).stream().filter(t -> t.at() >= since).toList();
    }

    @Override
    public List<Story> findStories(long updatedSince) {
        var articles = db.query(FIND_ARTICLES, ARTICLE, updatedSince).stream().collect(Collectors.groupingBy(StoryArticle::storyId));
        return db.query(FIND_STORIES, story(articles), updatedSince).stream().filter(s -> !s.articles().isEmpty()).toList();
    }

    @Override
    public Optional<Story> findStory(long id) {
        return db.query(FIND_STORY, story(Map.of(id, db.query(FIND_ARTICLES_OF, ARTICLE, id))), id).stream().filter(s -> !s.articles().isEmpty()).findFirst();
    }

    private static RowMapper<Story> story(Map<Long, List<StoryArticle>> articles) {
        return (rs, i) -> new Story(rs.getLong(1), NewsTopic.valueOf(rs.getString(2)), NewsTag.valueOf(rs.getString(3)), rs.getInt(4), rs.getString(5),
                rs.getBoolean(6), rs.getLong(7), rs.getObject(8, Long.class), rs.getString(9), rs.getString(10),
                articles.getOrDefault(rs.getLong(1), List.of()));
    }

    @Override
    public String findExcerpt(NewsTopic topic, String link) {
        return db.queryForList(FIND_EXCERPT, String.class, topic.name(), SessionTokens.sha256(link)).stream().filter(Objects::nonNull).findFirst().orElse("");
    }

    @Override
    public void saveExcerpt(NewsTopic topic, String link, String excerpt) {
        db.update(SAVE_EXCERPT, excerpt, topic.name(), SessionTokens.sha256(link));
    }

    @Override
    public void saveVietnamese(long storyId, String title, String summary) {
        db.update(SAVE_VIETNAMESE, title, summary, storyId);
    }

    @Override
    public Set<Long> findUnsummarised(long since, int lowestScore) {
        return new HashSet<>(db.queryForList(FIND_UNSUMMARISED, Long.class, since, lowestScore));
    }

    @Override
    public long countSummarised(long since) {
        return db.queryForObject(COUNT_SUMMARISED, Long.class, since);
    }

    @Override
    public void deleteBefore(long before) {
        db.update(DELETE_STORIES, before);
        for (NewsSource source : NewsSource.values()) if (source.format().dated()) db.update(DELETE_ARTICLES, before, source.name());
    }
}
