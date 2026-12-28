package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

@Repository
public class ExpenseConversationRepositoryImpl implements ExpenseConversationRepository {

    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String FIND_LABEL_ENC_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID_AND_REVISION =
            "select label_enc from spending_entry where user_id=? and id=? and revision=?";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE =
            "select id from spending_trip where user_id=? and active=true";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID =
            "select label_enc,amount,is_income from spending_entry where user_id=? and id=?";
    private static final String SUM_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON =
            "select coalesce(sum(case when is_income or refund_of is not null then amount else -amount end),0) from spending_entry where "
            + "user_id=? and spent_on between ? and ?";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID2 =
            "select amount,revision from spending_entry where user_id=? and id=?";
    private static final String LOCK_APP_USER_BY_ID2 =
            "select id from app_user where id=? for update";
    private static final String DELETE_SPENDING_ENTRY_BY_ID_AND_USER_ID_AND_AMOUNT =
            "delete from spending_entry where id=? and user_id=? and amount=? and revision=?";
    private static final String UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ACTIVE =
            "update spending_trip set active=false where user_id=? and active=true";
    private static final String INSERT_SPENDING_TRIP =
            "insert into spending_trip(user_id,title_enc) values (?,?)";
    private static final String UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ID =
            "update spending_trip set active=true where user_id=? and id=?";
    private static final String UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ID2 =
            "update spending_trip set active=false where user_id=? and id=?";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?,?)";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID =
            "select max(id) from spending_entry where user_id=?";

    private final JdbcTemplate db;

    public ExpenseConversationRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Long lockAppUserById(long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public List<String> findLabelEncOfSpendingEntryByUserIdAndIdAndRevision(long uid, long id, long revision) {
        return db.queryForList(FIND_LABEL_ENC_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID_AND_REVISION, String.class, uid, id, revision);
    }

    @Override
    public List<Long> findSpendingTripByUserIdAndActive(long uid) {
        return db.queryForList(FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE, Long.class, uid);
    }

    @Override
    public List<Map<String,Object>> findSpendingEntryByUserIdAndId(long uid, long id) {
        return db.queryForList(FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID, uid, id);
    }

    @Override
    public Long sumSpendingEntryByUserIdAndSpentOn(long uid, LocalDate spentOn, LocalDate day) {
        return db.queryForObject(SUM_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON, Long.class, uid, spentOn, day);
    }

    @Override
    public List<Map<String,Object>> findSpendingEntryByUserIdAndId2(Long userId, long id) {
        return db.queryForList(FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID2, userId, id);
    }

    @Override
    public Long lockAppUserById2(Long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID2, Long.class, uid);
    }

    @Override
    public int deleteSpendingEntryByIdAndUserIdAndAmount(long id, Long uid, long amount, long revision) {
        return db.update(DELETE_SPENDING_ENTRY_BY_ID_AND_USER_ID_AND_AMOUNT, id, uid, amount, revision);
    }

    @Override
    public int updateSpendingTripActiveByUserIdAndActive(long uid) {
        return db.update(UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ACTIVE, uid);
    }

    @Override
    public int insertSpendingTrip(long uid, String titleEnc) {
        return db.update(INSERT_SPENDING_TRIP, uid, titleEnc);
    }

    @Override
    public int updateSpendingTripActiveByUserIdAndId(long uid, long id) {
        return db.update(UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ID, uid, id);
    }

    @Override
    public int updateSpendingTripActiveByUserIdAndId2(long uid, long id) {
        return db.update(UPDATE_SPENDING_TRIP_ACTIVE_BY_USER_ID_AND_ID2, uid, id);
    }

    @Override
    public int insertSpendingEntry(long uid, Long tripId, java.sql.Date spentOn, long amount, String labelEnc, boolean income, String custom, Long walletId) {
        return db.update(INSERT_SPENDING_ENTRY, uid, tripId, spentOn, amount, labelEnc, income, custom, walletId);
    }

    @Override
    public Long findSpendingEntryByUserId(long uid) {
        return db.queryForObject(FIND_SPENDING_ENTRY_BY_USER_ID, Long.class, uid);
    }
}
