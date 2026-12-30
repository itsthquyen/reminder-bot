package vn.botnhacviec.autopilot.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.autopilot.repository.NoticeCountRepository;
import vn.botnhacviec.feature.constants.NoticeTopic;

import java.time.LocalDate;

@Repository
public class NoticeCountRepositoryImpl implements NoticeCountRepository {

    private static final String FIND = "select unanswered from auto_notice where user_id=? and topic=?";
    private static final String ADD = "update auto_notice set unanswered=unanswered+1,counted_on=? where user_id=? and topic=? and counted_on<?";
    private static final String INSERT = "insert into auto_notice(user_id,topic,unanswered,counted_on,asked) values(?,?,1,?,false)";
    private static final String RESET = "update auto_notice set unanswered=0 where user_id=? and topic=?";
    private static final String CLAIM_ASK = "update auto_notice set asked=true where user_id=? and topic=? and asked=false";

    private final JdbcTemplate db;

    public NoticeCountRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int count(long userId, NoticeTopic topic, LocalDate day) {
        if (db.queryForList(FIND, Integer.class, userId, topic.name()).isEmpty()) {
            db.update(INSERT, userId, topic.name(), day);
            return 1;
        }
        db.update(ADD, day, userId, topic.name(), day);
        return db.queryForObject(FIND, Integer.class, userId, topic.name());
    }

    @Override
    public void reset(long userId, NoticeTopic topic) {
        db.update(RESET, userId, topic.name());
    }

    @Override
    public boolean claimAsk(long userId, NoticeTopic topic) {
        return db.update(CLAIM_ASK, userId, topic.name()) == 1;
    }
}
