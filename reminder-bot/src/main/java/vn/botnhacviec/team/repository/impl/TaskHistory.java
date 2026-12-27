package vn.botnhacviec.team.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.time.Instant;
import java.time.ZoneId;
import java.sql.Timestamp;

@Repository
public class TaskHistory {
    private final JdbcTemplate db;
    public TaskHistory(JdbcTemplate db) { this.db=db; }

    public void record(long task,long actor,Instant at,Object from,Object to) {
        db.update("insert into task_history(task_id,actor_id,changed_at,previous_value,next_value) values(?,?,?,?,?)",
                task,actor,Timestamp.from(at),String.valueOf(from),String.valueOf(to));
    }

    public List<String> read(long workspace,long task,ZoneId zone) {
        return db.query("select h.* from task_history h join task t on h.task_id=t.id where t.workspace_id=? and t.id=? order by h.id",
                (r,i)->r.getTimestamp("changed_at").toInstant().atZone(zone).toLocalDateTime()+" #"+r.getLong("actor_id")
                        +" "+r.getString("previous_value")+" → "+r.getString("next_value"),workspace,task);
    }
}
