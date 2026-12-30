package vn.botnhacviec.reminder.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.reminder.dto.ReminderCare;
import vn.botnhacviec.reminder.repository.ReminderCareRepository;

import java.time.Period;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ReminderCareRepositoryImpl implements ReminderCareRepository {

    private static final String FIND = "select reminder_id,user_id,after_done,turns_enc,turn_index,ignored from reminder_care where reminder_id=?";
    private static final String UPDATE = "update reminder_care set after_done=?,turns_enc=?,turn_index=?,ignored=? where reminder_id=?";
    private static final String INSERT = "insert into reminder_care(after_done,turns_enc,turn_index,ignored,reminder_id,user_id) values(?,?,?,?,?,?)";
    private static final String ADD_SNOOZE = "update snooze_use set used=used+1 where user_id=? and choice=?";
    private static final String INSERT_SNOOZE = "insert into snooze_use(user_id,choice,used) values(?,?,1)";
    private static final String FIND_SNOOZES = "select choice,used from snooze_use where user_id=?";
    private static final String NAME_SEPARATOR = "\n";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public ReminderCareRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public Optional<ReminderCare> find(long reminderId) {
        return db.query(FIND, (rs, i) -> new ReminderCare(rs.getLong(1), rs.getLong(2), rs.getString(3) == null ? null : Period.parse(rs.getString(3)),
                rs.getString(4) == null ? List.of() : List.of(crypto.decryptText(rs.getString(4)).split(NAME_SEPARATOR)),
                rs.getInt(5), rs.getInt(6)), reminderId).stream().findFirst();
    }

    @Override
    public void save(ReminderCare care) {
        String after = care.afterDone() == null ? null : care.afterDone().toString();
        String turns = care.turns().isEmpty() ? null : crypto.encryptText(String.join(NAME_SEPARATOR, care.turns()));
        if (db.update(UPDATE, after, turns, care.turnIndex(), care.ignored(), care.reminderId()) == 0)
            db.update(INSERT, after, turns, care.turnIndex(), care.ignored(), care.reminderId(), care.userId());
    }

    @Override
    public void addSnooze(long userId, String choice) {
        if (db.update(ADD_SNOOZE, userId, choice) == 0) db.update(INSERT_SNOOZE, userId, choice);
    }

    @Override
    public Map<String, Integer> findSnoozes(long userId) {
        Map<String, Integer> out = new HashMap<>();
        db.query(FIND_SNOOZES, rs -> {
            out.put(rs.getString(1), rs.getInt(2));
        }, userId);
        return out;
    }
}
