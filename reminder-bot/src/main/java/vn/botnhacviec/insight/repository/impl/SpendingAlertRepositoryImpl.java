package vn.botnhacviec.insight.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.insight.repository.SpendingAlertRepository;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Repository
public class SpendingAlertRepositoryImpl implements SpendingAlertRepository {

    private static final String KEY = " where user_id=? and month_start=? and category=?";
    private static final String COUNT_MUTED = "select count(*) from budget_alert_state" + KEY + " and muted=true";
    private static final String FIND_SHOWN = "select shown_percent from budget_alert_state" + KEY;
    private static final String UPDATE_MUTED = "update budget_alert_state set muted=true" + KEY;
    private static final String UPDATE_SHOWN = "update budget_alert_state set shown_percent=?,shown_at=?" + KEY;
    private static final String UNMUTE = "update budget_alert_state set muted=false where user_id=? and month_start=?";
    private static final String INSERT_STATE = "insert into budget_alert_state(user_id,month_start,category,muted,shown_percent,shown_at) values(?,?,?,?,?,?)";
    private static final String FIND_LAST_WARNED =
            "select category from budget_alert_state where user_id=? and month_start=? and shown_at>=? order by shown_at desc, category desc";
    private static final String FIND_UNUSUAL = "select category from unusual_alert_log where user_id=? and month_start=?";
    private static final String UPDATE_UNUSUAL = "update unusual_alert_log set muted=?" + KEY;
    private static final String INSERT_UNUSUAL = "insert into unusual_alert_log(user_id,month_start,category,muted) values(?,?,?,?)";

    private final JdbcTemplate db;

    public SpendingAlertRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public boolean isBudgetMuted(long userId, LocalDate month, String category) {
        return db.queryForObject(COUNT_MUTED, Integer.class, userId, month, category) > 0;
    }

    @Override
    public void muteBudget(long userId, LocalDate month, String category) {
        if (db.update(UPDATE_MUTED, userId, month, category) == 0) db.update(INSERT_STATE, userId, month, category, true, 0, null);
    }

    @Override
    public void unmuteBudgets(long userId, LocalDate month) {
        db.update(UNMUTE, userId, month);
    }

    @Override
    public int findShownPercent(long userId, LocalDate month, String category) {
        return db.queryForList(FIND_SHOWN, Integer.class, userId, month, category).stream().findFirst().orElse(0);
    }

    @Override
    public void saveShownPercent(long userId, LocalDate month, String category, int percent, long shownAt) {
        if (db.update(UPDATE_SHOWN, percent, shownAt, userId, month, category) == 0) db.update(INSERT_STATE, userId, month, category, false, percent, shownAt);
    }

    @Override
    public Optional<String> findLastWarned(long userId, LocalDate month, long since) {
        return db.queryForList(FIND_LAST_WARNED, String.class, userId, month, since).stream().findFirst();
    }

    @Override
    public Set<String> findMutedUnusual(long userId, LocalDate month) {
        return new HashSet<>(db.queryForList(FIND_UNUSUAL + " and muted=true", String.class, userId, month));
    }

    @Override
    public Set<String> findReportedUnusual(long userId, LocalDate month) {
        return new HashSet<>(db.queryForList(FIND_UNUSUAL, String.class, userId, month));
    }

    @Override
    public void saveUnusual(long userId, LocalDate month, String category, boolean muted) {
        if (db.update(UPDATE_UNUSUAL, muted, userId, month, category) == 0) db.update(INSERT_UNUSUAL, userId, month, category, muted);
    }
}
