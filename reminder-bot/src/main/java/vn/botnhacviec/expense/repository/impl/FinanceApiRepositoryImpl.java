package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.TripDto;
import vn.botnhacviec.expense.repository.FinanceApiRepository;

import java.time.*;
import java.util.*;
import java.util.List;

@Repository
public class FinanceApiRepositoryImpl implements FinanceApiRepository {

    private static final String FIND_SPENDING_TRIP_BY_USER_ID =
            "select id,title_enc,active from spending_trip where user_id=? order by active desc,id desc";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON =
            "select spent_on,is_income,refund_of,amount from spending_entry where user_id=? and spent_on>=?";
    private static final String COUNT_SPENDING_TRIP_BY_ID_AND_USER_ID =
            "select count(*) from spending_trip where id=? and user_id=?";
    private static final String FIND_WALLET_ID_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID =
            "select wallet_id from spending_entry where user_id=? and id=?";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values(?,?,?,?,?,?,?,?)";
    private static final String UPDATE_SPENDING_ENTRY_REVISION_TRIP_ID_BY_ID_AND_USER_ID =
            "update spending_entry set revision=revision+1,trip_id=?,spent_on=?,amount=?,label_enc=?,is_income=?,category_override=case when ? then null else category_override end,wallet_id=? where id=? and user_id=?";
    private static final String FIND_REVISION_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID =
            "select revision from spending_entry where user_id=? and id=?";
    private static final String DELETE_SPENDING_ENTRY_BY_ID_AND_USER_ID =
            "delete from spending_entry where id=? and user_id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public FinanceApiRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<TripDto> findSpendingTripByUserId(Long uid) {
        return db.query(FIND_SPENDING_TRIP_BY_USER_ID, (rs,i) -> new TripDto(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getBoolean(3)), uid);
    }

    @Override
    public void findSpendingEntryByUserIdAndSpentOn(TreeMap<String,long[]> sums, Long uid, java.sql.Date spentOn) {
        db.query(FIND_SPENDING_ENTRY_BY_USER_ID_AND_SPENT_ON, rs -> {
            var key = rs.getDate(1).toLocalDate().toString().substring(0,7);
            var cell = sums.get(key);
            if (cell==null) return;
            long amount = rs.getLong(4);
            if (rs.getBoolean(2)) cell[0]=Math.addExact(cell[0],amount);
            else cell[1]=Math.addExact(cell[1],rs.getObject(3)==null?amount:-amount);
        }, uid, spentOn);
    }

    @Override
    public Long countSpendingTripByIdAndUserId(Long id, long uid) {
        return db.queryForObject(COUNT_SPENDING_TRIP_BY_ID_AND_USER_ID, Long.class, id, uid);
    }

    @Override
    public Long findWalletIdOfSpendingEntryByUserIdAndId(long uid, Long id) {
        return db.queryForObject(FIND_WALLET_ID_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID, Long.class, uid, id);
    }

    @Override
    public int insertSpendingEntry(long uid, Long tripId, java.sql.Date day, long amount, String label, Boolean isIncome, Object categoryOverride, Long wallet) {
        return db.update(INSERT_SPENDING_ENTRY, uid, tripId, day, amount, label, isIncome, categoryOverride, wallet);
    }

    @Override
    public int updateSpendingEntryRevisionTripIdByIdAndUserId(Long tripId, java.sql.Date day, long amount, String label, Boolean isIncome, Boolean value, Long wallet, Long id, long uid) {
        return db.update(UPDATE_SPENDING_ENTRY_REVISION_TRIP_ID_BY_ID_AND_USER_ID, tripId, day, amount, label, isIncome, value, wallet, id, uid);
    }

    @Override
    public List<Long> findRevisionOfSpendingEntryByUserIdAndId(long uid, long id) {
        return db.queryForList(FIND_REVISION_OF_SPENDING_ENTRY_BY_USER_ID_AND_ID, Long.class, uid, id);
    }

    @Override
    public int deleteSpendingEntryByIdAndUserId(long id, Long uid) {
        return db.update(DELETE_SPENDING_ENTRY_BY_ID_AND_USER_ID, id, uid);
    }
}
