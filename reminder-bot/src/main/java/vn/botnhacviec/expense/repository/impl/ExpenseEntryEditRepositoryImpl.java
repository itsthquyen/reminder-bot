package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.dto.EntryPart;
import vn.botnhacviec.expense.repository.ExpenseEntryEditRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

@Repository
public class ExpenseEntryEditRepositoryImpl implements ExpenseEntryEditRepository {

    private static final String FIND_SPENDING_PART_BY_USER_ID =
            "select entry_id,label_enc,amount,remainder from spending_part where user_id=? order by id";
    private static final String COUNT_SPENDING_ENTRY_BY_ENTRY_ID =
            "select count(*) from spending_entry where user_id=? and (refund_of=? or (id=? and (recurring_id is not null or transfer_id is not null or bill_id is not null or refund_of is not null or exists(select 1 from spending_part where entry_id=?))))";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE =
            "select id from spending_trip where user_id=? and active=true";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,wallet_id) values(?,?,?,?,?,false,?)";
    private static final String FIND_SPENDING_ENTRY_BY_USER_ID =
            "select max(id) from spending_entry where user_id=?";
    private static final String DELETE_SPENDING_PART_BY_USER_ID_AND_ENTRY_ID =
            "delete from spending_part where user_id=? and entry_id=?";
    private static final String INSERT_SPENDING_PART =
            "insert into spending_part(user_id,entry_id,label_enc,amount,remainder) values(?,?,?,?,?)";
    private static final String UPDATE_SPENDING_ENTRY_AMOUNT_BY_USER_ID_AND_ID_AND_REVISION =
            "update spending_entry set amount=?,revision=revision+1 where user_id=? and id=? and revision=?";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID =
            "select id,title_enc from spending_trip where user_id=?";
    private static final String UPDATE_SPENDING_ENTRY_SPENT_ON_BY_USER_ID_AND_ID =
            "update spending_entry set spent_on=?,revision=revision+1 where user_id=? and id=?";
    private static final String UPDATE_SPENDING_ENTRY_CATEGORY_OVERRIDE_BY_USER_ID_AND_ID =
            "update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=?";
    private static final String INSERT_SPENDING_TRIP =
            "insert into spending_trip(user_id,title_enc,active) values(?,?,false)";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID2 =
            "select max(id) from spending_trip where user_id=?";
    private static final String UPDATE_SPENDING_ENTRY_TRIP_ID_BY_USER_ID_AND_ID =
            "update spending_entry set trip_id=?,revision=revision+1 where user_id=? and id=?";
    private static final String SUM_SPENDING_ENTRY_BY_USER_ID_AND_REFUND_OF =
            "select coalesce(sum(amount),0) from spending_entry where user_id=? and refund_of=?";
    private static final String UPDATE_SPENDING_ENTRY_REVISION_AMOUNT_BY_USER_ID_AND_ID_AND_REVISION =
            "update spending_entry set revision=revision+1,amount=? where user_id=? and id=? and revision=?";
    private static final String INSERT_SPENDING_ENTRY2 =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,refund_of,category_override,wallet_id) "
                    +"select user_id,trip_id,?,?,label_enc,false,id,category_override,wallet_id from spending_entry where user_id=? and id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public ExpenseEntryEditRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public void findSpendingPartByUserId(Map<Long,List<EntryPart>> result, long uid) {
        db.query(FIND_SPENDING_PART_BY_USER_ID, rs->{
            result.computeIfAbsent(rs.getLong(1),k->new ArrayList<>()).add(
                    new EntryPart(crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getBoolean(4)));
        }, uid);
    }

    @Override
    public Long countSpendingEntryByEntryId(long uid, long id) {
        return db.queryForObject(COUNT_SPENDING_ENTRY_BY_ENTRY_ID, Long.class, uid, id, id, id);
    }

    @Override
    public List<EditableEntry> findSpendingEntryByUserIdAndRefundOfAndTransferId(long id, Object [] userId) {
        return db.query("select id,label_enc,amount,revision,is_income,trip_id from spending_entry where user_id=? and refund_of is null and transfer_id is null and bill_id is null and recurring_id is null "
                        +(id==0?"":"and id=? ")+"order by id desc limit 100", (rs,i)->new EditableEntry(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getLong(4),
                        rs.getBoolean(5),rs.getObject(6,Long.class)), userId);
    }

    @Override
    public List<Long> findSpendingTripByUserIdAndActive(long uid) {
        return db.queryForList(FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE, Long.class, uid);
    }

    @Override
    public int insertSpendingEntry(long uid, Long trip, LocalDate date, long amount, String labelEnc, Long walletId) {
        return db.update(INSERT_SPENDING_ENTRY, uid, trip, date, amount, labelEnc, walletId);
    }

    @Override
    public Long findSpendingEntryByUserId(long uid) {
        return db.queryForObject(FIND_SPENDING_ENTRY_BY_USER_ID, Long.class, uid);
    }

    @Override
    public int deleteSpendingPartByUserIdAndEntryId(long uid, long id) {
        return db.update(DELETE_SPENDING_PART_BY_USER_ID_AND_ENTRY_ID, uid, id);
    }

    @Override
    public int insertSpendingPart(long uid, long id, String labelEnc, long amount, boolean remainder) {
        return db.update(INSERT_SPENDING_PART, uid, id, labelEnc, amount, remainder);
    }

    @Override
    public int updateSpendingEntryAmountByUserIdAndIdAndRevision(long next, long uid, long id, long version) {
        return db.update(UPDATE_SPENDING_ENTRY_AMOUNT_BY_USER_ID_AND_ID_AND_REVISION, next, uid, id, version);
    }

    @Override
    public List<AbstractMap.SimpleEntry<Long,String>> findSpendingTripByUserId(long uid) {
        return db.query(FIND_SPENDING_TRIP_BY_USER_ID, (rs,i)->
                        new AbstractMap.SimpleEntry<>(rs.getLong(1),crypto.decryptText(rs.getString(2))), uid);
    }

    @Override
    public int updateSpendingEntrySpentOnByUserIdAndId(LocalDate spentOn, long uid, long id) {
        return db.update(UPDATE_SPENDING_ENTRY_SPENT_ON_BY_USER_ID_AND_ID, spentOn, uid, id);
    }

    @Override
    public int updateSpendingEntryCategoryOverrideByUserIdAndId(String categoryOverride, long uid, long id) {
        return db.update(UPDATE_SPENDING_ENTRY_CATEGORY_OVERRIDE_BY_USER_ID_AND_ID, categoryOverride, uid, id);
    }

    @Override
    public int insertSpendingTrip(long uid, String titleEnc) {
        return db.update(INSERT_SPENDING_TRIP, uid, titleEnc);
    }

    @Override
    public Long findSpendingTripByUserId2(long uid) {
        return db.queryForObject(FIND_SPENDING_TRIP_BY_USER_ID2, Long.class, uid);
    }

    @Override
    public int updateSpendingEntryTripIdByUserIdAndId(Long tripId, long uid, long id) {
        return db.update(UPDATE_SPENDING_ENTRY_TRIP_ID_BY_USER_ID_AND_ID, tripId, uid, id);
    }

    @Override
    public Long sumSpendingEntryByUserIdAndRefundOf(long uid, long id) {
        return db.queryForObject(SUM_SPENDING_ENTRY_BY_USER_ID_AND_REFUND_OF, Long.class, uid, id);
    }

    @Override
    public int updateSpendingEntryRevisionAmountByUserIdAndIdAndRevision(long amount, long uid, long id, long version) {
        return db.update(UPDATE_SPENDING_ENTRY_REVISION_AMOUNT_BY_USER_ID_AND_ID_AND_REVISION, amount, uid, id, version);
    }

    @Override
    public int insertSpendingEntry2(LocalDate date, long value, long uid, long id) {
        return db.update(INSERT_SPENDING_ENTRY2, date, value, uid, id);
    }
}
