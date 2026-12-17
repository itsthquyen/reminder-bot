package vn.botnhacviec.conversation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

/** Aggregate reasons only. No message content, amount, prompt or display name. */
@Service
public class ConversationFeedback {
    public enum Reason {
        UNIT("Thiếu đơn vị tiền"), DIRECTION("Chưa rõ thu hay chi"), WHO("Chưa rõ trả cho ai"),
        UNCLEAR("Chưa hiểu yêu cầu"), DUPLICATE("Cần kiểm tra khoản lặp");
        private final String label;
        Reason(String label) { this.label=label; }
    }
    public record Count(String label,long total) {}
    private final JdbcTemplate db;
    ConversationFeedback(JdbcTemplate db) {this.db=db;}

    @Transactional
    public void record(long uid,LocalDate date,Reason reason) {
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        int n=db.update("update conversation_feedback set occurrences=occurrences+1 where id=(select max(id) from conversation_feedback where user_id=? and observed_on=? and reason=?)",
                uid,date,reason.name());
        if(n==0) db.update("insert into conversation_feedback(user_id,observed_on,reason) values(?,?,?)",uid,date,reason.name());
        db.update("delete from conversation_feedback where user_id=? and observed_on<?",uid,date.minusDays(27));
    }

    public List<Count> week(long uid,LocalDate date) {
        return db.query("select reason,sum(occurrences) from conversation_feedback where user_id=? and observed_on between ? and ? group by reason order by sum(occurrences) desc,reason",
                (rs,n)->new Count(Reason.valueOf(rs.getString(1)).label,rs.getLong(2)),uid,date.minusDays(6),date);
    }

    public String describe(long uid,LocalDate date) {
        var out=new StringBuilder("Những lần bot cần hỏi lại · 7 ngày qua");
        var counts=week(uid,date);
        if(counts.isEmpty()) return out+"\nChưa có trường hợp nào được thống kê.";
        for(var count:counts) out.append("\n• ").append(count.label()).append(" · ").append(count.total());
        return out+"\nChỉ thống kê số lần. Dùng /hoc để dạy cách nói riêng hoặc /chitieu để xem ví dụ.";
    }
}
