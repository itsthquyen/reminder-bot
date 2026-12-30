package vn.botnhacviec.ainews.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.dto.Score;
import vn.botnhacviec.ainews.dto.SourceState;
import vn.botnhacviec.ainews.dto.Story;
import vn.botnhacviec.ainews.dto.StoryArticle;
import vn.botnhacviec.ainews.repository.AiNewsRepository;
import vn.botnhacviec.common.utils.SessionTokens;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class AiNewsRepositoryImpl implements AiNewsRepository {

    private static final String FIND_STATES = "select source,etag,last_modified,next_at,failures,ok_at,fresh_at,warned from ai_news_source";
    private static final String UPDATE_STATE =
            "update ai_news_source set etag=?,last_modified=?,next_at=?,failures=?,ok_at=?,fresh_at=?,warned=? where source=?";
    private static final String INSERT_STATE =
            "insert into ai_news_source(etag,last_modified,next_at,failures,ok_at,fresh_at,warned,source) values(?,?,?,?,?,?,?,?)";
    private static final String COUNT_LINK = "select count(*) from ai_news_article where link_hash=?";
    private static final String INSERT_ARTICLE =
            "insert into ai_news_article(link_hash,story_id,source,link,title,excerpt,published_at,seen_at) values(?,?,?,?,?,?,?,?)";
    private static final String INSERT_STORY =
            "insert into ai_news_story(tag,score,reasons,push,first_at,updated_at,asked_ai) values(?,?,?,?,?,?,false)";
    private static final String LAST_STORY = "select max(id) from ai_news_story";
    private static final String UPDATE_STORY = "update ai_news_story set tag=?,score=?,reasons=?,push=?,updated_at=? where id=?";
    private static final String SELECT_STORY = "select id,tag,score,reasons,push,first_at,summary from ai_news_story";
    private static final String FIND_STORIES = SELECT_STORY + " where first_at>=? order by first_at desc,id desc";
    private static final String FIND_STORY = SELECT_STORY + " where id=?";
    private static final String SELECT_ARTICLE = "select a.story_id,a.source,a.link,a.title,a.excerpt,a.published_at,a.seen_at from ai_news_article a";
    private static final String FIND_ARTICLES = SELECT_ARTICLE + " join ai_news_story s on s.id=a.story_id where s.first_at>=? order by a.id";
    private static final String FIND_ARTICLES_OF = SELECT_ARTICLE + " where a.story_id=? order by a.id";
    private static final String SAVE_SUMMARY = "update ai_news_story set summary=?,asked_ai=true where id=?";
    private static final String FIND_UNSUMMARISED = "select id from ai_news_story where asked_ai=false and first_at>=? and score>=?";
    private static final String COUNT_SUMMARISED = "select count(*) from ai_news_story where asked_ai=true and first_at>=?";
    private static final String DELETE_STORIES = "delete from ai_news_story where first_at<?";
    private static final int MAX_REASONS = 200;

    private static final RowMapper<StoryArticle> ARTICLE = (rs, i) -> new StoryArticle(rs.getLong(1), NewsSource.valueOf(rs.getString(2)), rs.getString(3),
            rs.getString(4), rs.getString(5), rs.getLong(6), rs.getLong(7));

    private final JdbcTemplate db;

    public AiNewsRepositoryImpl(JdbcTemplate db) {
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
    public Set<String> findSeen(Collection<String> links) {
        Set<String> seen = new HashSet<>();
        for (String link : links) if (db.queryForObject(COUNT_LINK, Integer.class, SessionTokens.sha256(link)) > 0) seen.add(link);
        return seen;
    }

    @Override
    public void remember(NewsSource source, NewsItem item, long now) {
        insert(null, source, item, now);
    }

    private void insert(Long storyId, NewsSource source, NewsItem item, long now) {
        db.update(INSERT_ARTICLE, SessionTokens.sha256(item.link()), storyId, source.name(), item.link(), item.title() == null ? "" : item.title(),
                item.excerpt(), item.at() == null ? now : item.at().getEpochSecond(), now);
    }

    @Override
    public long addStory(NewsTag tag, int points, String reasons, boolean push, long now) {
        db.update(INSERT_STORY, tag.name(), points, brief(reasons), push, now, now);
        return db.queryForObject(LAST_STORY, Long.class);
    }

    private static String brief(String reasons) {
        return reasons.length() <= MAX_REASONS ? reasons : reasons.substring(0, MAX_REASONS);
    }

    @Override
    public void addArticle(long storyId, NewsSource source, NewsItem item, long now) {
        insert(storyId, source, item, now);
    }

    @Override
    public void updateStory(long storyId, Score score, boolean push, long now) {
        db.update(UPDATE_STORY, score.tag().name(), score.points(), brief(score.reasons()), push, now, storyId);
    }

    @Override
    public List<Story> findStories(long since) {
        var articles = db.query(FIND_ARTICLES, ARTICLE, since).stream().collect(Collectors.groupingBy(StoryArticle::storyId));
        return db.query(FIND_STORIES, story(articles), since).stream().filter(s -> !s.articles().isEmpty()).toList();
    }

    @Override
    public Optional<Story> findStory(long id) {
        return db.query(FIND_STORY, story(Map.of(id, db.query(FIND_ARTICLES_OF, ARTICLE, id))), id).stream().filter(s -> !s.articles().isEmpty()).findFirst();
    }

    private static RowMapper<Story> story(Map<Long, List<StoryArticle>> articles) {
        return (rs, i) -> new Story(rs.getLong(1), NewsTag.valueOf(rs.getString(2)), rs.getInt(3), rs.getString(4), rs.getBoolean(5), rs.getLong(6),
                rs.getString(7), articles.getOrDefault(rs.getLong(1), List.of()));
    }

    @Override
    public void saveSummary(long storyId, String summary) {
        db.update(SAVE_SUMMARY, summary, storyId);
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
    }
}
