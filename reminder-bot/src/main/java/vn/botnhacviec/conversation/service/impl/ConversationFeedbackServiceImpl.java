package vn.botnhacviec.conversation.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.conversation.constants.ConversationFeedbackMessages;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;

import java.time.LocalDate;
import java.util.List;

@Service
public class ConversationFeedbackServiceImpl implements ConversationFeedbackService {
    private final JdbcTemplate db;
    public ConversationFeedbackServiceImpl(JdbcTemplate db) {this.db=db;}

    @Override
    @Transactional
    public void record(long uid,LocalDate date,Reason reason) {
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        int n=db.update("update conversation_feedback set occurrences=occurrences+1 where id=(select max(id) from conversation_feedback where user_id=? and observed_on=? and reason=?)",
                uid,date,reason.name());
        if(n==0) db.update("insert into conversation_feedback(user_id,observed_on,reason) values(?,?,?)",uid,date,reason.name());
        db.update("delete from conversation_feedback where user_id=? and observed_on<?",uid,date.minusDays(27));
    }

    private List<Count> week(long uid,LocalDate date) {
        return db.query("select reason,sum(occurrences) from conversation_feedback where user_id=? and observed_on between ? and ? group by reason order by sum(occurrences) desc,reason",
                (rs,n)->new Count(Reason.valueOf(rs.getString(1)).label(),rs.getLong(2)),uid,date.minusDays(6),date);
    }

    @Override
    public String describe(long uid,LocalDate date) {
        var out=new StringBuilder(ConversationFeedbackMessages.NHUNG_LAN_BOT_CAN_HOI);
        var counts=week(uid,date);
        if(counts.isEmpty()) return ConversationFeedbackMessages.CHUA_CO_TRUONG_HOP_NAO.formatted(out);
        for(var count:counts) out.append("\n• ").append(count.label()).append(" · ").append(count.total());
        return ConversationFeedbackMessages.CHI_THONG_KE_SO_LAN.formatted(out);
    }
}
