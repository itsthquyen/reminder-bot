package vn.botnhacviec.feedback.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.dto.FeedbackCount;
import vn.botnhacviec.feedback.repository.ConversationFeedbackRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

@Repository
public class ConversationFeedbackRepositoryImpl implements ConversationFeedbackRepository {

    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String UPDATE_CONVERSATION_FEEDBACK_OCCURRENCES_BY_USER_ID_AND_OBSERVED_ON_AND_REASON =
            "update conversation_feedback set occurrences=occurrences+1 where id=(select max(id) from conversation_feedback where "
            + "user_id=? and observed_on=? and reason=?)";
    private static final String INSERT_CONVERSATION_FEEDBACK =
            "insert into conversation_feedback(user_id,observed_on,reason) values(?,?,?)";
    private static final String DELETE_CONVERSATION_FEEDBACK_BY_USER_ID_AND_OBSERVED_ON =
            "delete from conversation_feedback where user_id=? and observed_on<?";
    private static final String SUM_CONVERSATION_FEEDBACK_BY_USER_ID_AND_OBSERVED_ON =
            "select reason,sum(occurrences) from conversation_feedback where user_id=? and observed_on between ? and ? group by reason "
            + "order by sum(occurrences) desc,reason";

    private final JdbcTemplate db;

    public ConversationFeedbackRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Long lockAppUserById(long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public int updateConversationFeedbackOccurrencesByUserIdAndObservedOnAndReason(long uid, LocalDate date, String reason) {
        return db.update(UPDATE_CONVERSATION_FEEDBACK_OCCURRENCES_BY_USER_ID_AND_OBSERVED_ON_AND_REASON, uid, date, reason);
    }

    @Override
    public int insertConversationFeedback(long uid, LocalDate date, String reason) {
        return db.update(INSERT_CONVERSATION_FEEDBACK, uid, date, reason);
    }

    @Override
    public int deleteConversationFeedbackByUserIdAndObservedOn(long uid, LocalDate observedOn) {
        return db.update(DELETE_CONVERSATION_FEEDBACK_BY_USER_ID_AND_OBSERVED_ON, uid, observedOn);
    }

    @Override
    public List<FeedbackCount> sumConversationFeedbackByUserIdAndObservedOn(long uid, LocalDate observedOn, LocalDate date) {
        return db.query(SUM_CONVERSATION_FEEDBACK_BY_USER_ID_AND_OBSERVED_ON,
                (rs,n)->new FeedbackCount(FeedbackReason.valueOf(rs.getString(1)).label(),rs.getLong(2)), uid, observedOn, date);
    }
}
