package vn.botnhacviec.nag.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.nag.dto.Nag;
import vn.botnhacviec.nag.dto.NagSetting;
import vn.botnhacviec.nag.repository.NagRepository;

import java.util.List;
import java.util.Optional;

@Repository
public class NagRepositoryImpl implements NagRepository {

    private static final String COLUMNS = "select reminder_id,user_id,every_minutes,max_times,sent_count,next_at from reminder_nag ";
    private static final String FIND = COLUMNS + "where reminder_id=?";
    private static final String FIND_BY_USER = COLUMNS + "where user_id=? order by reminder_id";
    private static final String FIND_DUE = COLUMNS + "where next_at<=? order by next_at limit ?";
    private static final String INSERT = "insert into reminder_nag(every_minutes,max_times,sent_count,next_at,user_id,reminder_id) values(?,?,?,?,?,?)";
    private static final String UPDATE = "update reminder_nag set every_minutes=?,max_times=?,sent_count=?,next_at=? where user_id=? and reminder_id=?";
    private static final String ADVANCE = "update reminder_nag set sent_count=?,next_at=? where reminder_id=? and next_at=? and sent_count=?";
    private static final String UPDATE_NEXT = "update reminder_nag set sent_count=?,next_at=? where reminder_id=?";
    private static final String DELETE = "delete from reminder_nag where reminder_id=?";
    private static final String FIND_SETTING = "select enabled,every_minutes,quiet_night from reminder_nag_setting where user_id=?";
    private static final String UPDATE_SETTING = "update reminder_nag_setting set enabled=?,every_minutes=?,quiet_night=? where user_id=?";
    private static final String INSERT_SETTING = "insert into reminder_nag_setting(enabled,every_minutes,quiet_night,user_id) values(?,?,?,?)";
    private static final RowMapper<Nag> NAG = (rs, i) ->
            new Nag(rs.getLong(1), rs.getLong(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getObject(6, Long.class));

    private final JdbcTemplate db;

    public NagRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public void save(Nag nag) {
        Object[] values = {nag.everyMinutes(), nag.maxTimes(), nag.sentCount(), nag.nextAt(), nag.userId(), nag.reminderId()};
        if (db.update(UPDATE, values) == 0) db.update(INSERT, values);
    }

    @Override
    public Optional<Nag> find(long reminderId) {
        return db.query(FIND, NAG, reminderId).stream().findFirst();
    }

    @Override
    public List<Nag> findByUser(long userId) {
        return db.query(FIND_BY_USER, NAG, userId);
    }

    @Override
    public List<Nag> findDue(long now, int limit) {
        return db.query(FIND_DUE, NAG, now, limit);
    }

    @Override
    public boolean advance(Nag seen, int sentCount, Long nextAt) {
        return db.update(ADVANCE, sentCount, nextAt, seen.reminderId(), seen.nextAt(), seen.sentCount()) == 1;
    }

    @Override
    public void updateNext(long reminderId, int sentCount, Long nextAt) {
        db.update(UPDATE_NEXT, sentCount, nextAt, reminderId);
    }

    @Override
    public void delete(long reminderId) {
        db.update(DELETE, reminderId);
    }

    @Override
    public Optional<NagSetting> findSetting(long userId) {
        return db.query(FIND_SETTING, (rs, i) -> new NagSetting(rs.getBoolean(1), rs.getInt(2), rs.getBoolean(3)), userId).stream().findFirst();
    }

    @Override
    public void saveSetting(long userId, NagSetting setting) {
        Object[] values = {setting.enabled(), setting.everyMinutes(), setting.quietNight(), userId};
        if (db.update(UPDATE_SETTING, values) == 0) db.update(INSERT_SETTING, values);
    }
}
