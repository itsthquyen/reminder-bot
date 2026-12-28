package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.expense.repository.ExpenseBatchRepository;

import java.time.*;
import java.util.*;

@Repository
public class ExpenseBatchRepositoryImpl implements ExpenseBatchRepository {

    private static final String FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE =
            "select id from spending_trip where user_id=? and active=true";
    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE2 =
            "select id from spending_trip where user_id=? and active=true";
    private static final String COUNT_FINANCE_WALLET_BY_ID_AND_USER_ID_AND_ARCHIVED =
            "select count(*) from finance_wallet where id=? and user_id=? and archived=false";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?,?)";
    private static final String FIND_TIMEZONE_OF_APP_USER_BY_ID =
            "select timezone from app_user where id=?";

    private final JdbcTemplate db;

    public ExpenseBatchRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<Long> findSpendingTripByUserIdAndActive(long uid) {
        return db.queryForList(FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE, Long.class, uid);
    }

    @Override
    public Long lockAppUserById(Long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public List<Long> findSpendingTripByUserIdAndActive2(Long uid) {
        return db.queryForList(FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE2, Long.class, uid);
    }

    @Override
    public Long countFinanceWalletByIdAndUserIdAndArchived(Long id, Long uid) {
        return db.queryForObject(COUNT_FINANCE_WALLET_BY_ID_AND_USER_ID_AND_ARCHIVED, Long.class, id, uid);
    }

    @Override
    public int insertSpendingEntry(Long uid, Long tripId, java.sql.Date spentOn, long amount, String labelEnc, boolean isIncome,
            Object categoryOverride, Long walletId) {
        return db.update(INSERT_SPENDING_ENTRY, uid, tripId, spentOn, amount, labelEnc, isIncome, categoryOverride, walletId);
    }

    @Override
    public String findTimezoneOfAppUserById(Long uid) {
        return db.queryForObject(FIND_TIMEZONE_OF_APP_USER_BY_ID, String.class, uid);
    }

    @Override
    public long countSameEntry(long uid, Long trip, LocalDate day, long amount, boolean income) {
        String sql = "select count(*) from spending_entry where user_id=? and spent_on=? and amount=? and is_income=?";
        var date = java.sql.Date.valueOf(day);
        return trip == null ? db.queryForObject(sql + " and trip_id is null", Long.class, uid, date, amount, income)
                : db.queryForObject(sql + " and trip_id=?", Long.class, uid, date, amount, income, trip);
    }
}
