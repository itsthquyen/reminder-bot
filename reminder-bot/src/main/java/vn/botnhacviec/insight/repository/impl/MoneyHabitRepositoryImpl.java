package vn.botnhacviec.insight.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.insight.dto.MoneyHabit;
import vn.botnhacviec.insight.repository.MoneyHabitRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MoneyHabitRepositoryImpl implements MoneyHabitRepository {

    private static final String SELECT = "select user_id,evening_on,evening_at,last_evening_on,ignored,invited_on from money_habit";
    private static final String FIND = SELECT + " where user_id=?";
    private static final String FIND_ON = SELECT + " where evening_on=true";
    private static final String UPDATE = "update money_habit set evening_on=?,evening_at=?,ignored=0 where user_id=?";
    private static final String UPDATE_INVITED = "update money_habit set invited_on=? where user_id=?";
    private static final String INSERT =
            "insert into money_habit(user_id,evening_on,evening_at,last_evening_on,ignored,invited_on) values(?,?,?,null,0,?)";
    private static final String CLAIM = "update money_habit set last_evening_on=? where user_id=? and (last_evening_on is null or last_evening_on<?)";
    private static final String UPDATE_IGNORED = "update money_habit set ignored=?,evening_on=? where user_id=?";
    private static final String COUNT_DAYS = "select count(distinct spent_on) from spending_entry where user_id=? and spent_on>=?";
    private static final RowMapper<MoneyHabit> ROW = (rs, i) -> new MoneyHabit(rs.getLong(1), rs.getBoolean(2), rs.getObject(3, LocalTime.class),
            rs.getObject(4, LocalDate.class), rs.getInt(5), rs.getObject(6, LocalDate.class));

    private final JdbcTemplate db;

    public MoneyHabitRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Optional<MoneyHabit> find(long userId) {
        return db.query(FIND, ROW, userId).stream().findFirst();
    }

    @Override
    public List<MoneyHabit> findOn() {
        return db.query(FIND_ON, ROW);
    }

    @Override
    public void save(long userId, boolean on, LocalTime at) {
        if (db.update(UPDATE, on, at, userId) == 0) db.update(INSERT, userId, on, at, null);
    }

    @Override
    public void saveInvited(long userId, LocalTime at, LocalDate day) {
        if (db.update(UPDATE_INVITED, day, userId) == 0) db.update(INSERT, userId, false, at, day);
    }

    @Override
    public boolean claim(long userId, LocalDate day) {
        return db.update(CLAIM, day, userId, day) == 1;
    }

    @Override
    public void saveIgnored(long userId, int ignored, boolean on) {
        db.update(UPDATE_IGNORED, ignored, on, userId);
    }

    @Override
    public int countDays(long userId, LocalDate from) {
        return db.queryForObject(COUNT_DAYS, Integer.class, userId, from);
    }
}
