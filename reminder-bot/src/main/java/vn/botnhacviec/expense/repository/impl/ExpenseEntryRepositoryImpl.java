package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.repository.ExpenseEntryRepository;

import java.time.*;
import java.util.*;
import java.util.List;

@Repository
public class ExpenseEntryRepositoryImpl implements ExpenseEntryRepository {

    private static final String FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID =
            "select amount,revision,is_income from spending_entry where user_id=? and id=?";
    private static final String UPDATE_SPENDING_ENTRY_LABEL_ENC_BY_USER_ID_AND_ID_AND_REVISION =
            "update spending_entry set label_enc=?,revision=revision+1 where user_id=? and id=? and revision=?";
    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String FIND_SPENDING_TRIP_BY_USER_ID =
            "select id,title_enc,active from spending_trip where user_id=? order by id desc";
    private static final String DELETE_FINANCE_PROPOSAL_BY_USER_ID =
            "delete from finance_proposal where user_id in (?,?)";
    private static final String UPDATE_FINANCE_WALLET_USER_ID_IS_DEFAULT_BY_USER_ID =
            "update finance_wallet set user_id=?,is_default=false where user_id=?";
    private static final String DELETE_PERSONAL_CONTEXT_BY_USER_ID =
            "delete from personal_context where user_id in (?,?)";
    private static final String DELETE_PERSONAL_RECEIPT_BY_USER_ID =
            "delete from personal_receipt where account_id in (select id from channel_account where user_id in (?,?))";
    private static final String UPDATE_PERSONAL_ITEM_USER_ID_BY_USER_ID =
            "update personal_item set user_id=? where user_id=?";
    private static final String UPDATE_SPENDING_TRIP_USER_ID_ACTIVE_BY_USER_ID =
            "update spending_trip set user_id=?, active=false where user_id=?";
    private static final String UPDATE_SPENDING_ENTRY_USER_ID_BY_USER_ID =
            "update spending_entry set user_id=? where user_id=?";
    private static final String DELETE_CONVERSATION_FOCUS_BY_USER_ID =
            "delete from conversation_focus where account_id in (select id from channel_account where user_id in (?,?))";
    private static final String DELETE_FINANCE_SESSION_BY_USER_ID =
            "delete from finance_session where user_id in (?,?)";
    private static final String UPDATE_PERSONAL_DEBT_USER_ID_BY_USER_ID =
            "update personal_debt set user_id=? where user_id=?";
    private static final String UPDATE_SPENDING_ENTRY_REVISION_AMOUNT_BY_USER_ID_AND_ID =
            "update spending_entry set revision=revision+1,amount=? where user_id=? and id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public ExpenseEntryRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<Map<String,Object>> findSpendingEntryByUserIdAndId(long uid, long id) {
        return db.queryForList(FIND_SPENDING_ENTRY_BY_USER_ID_AND_ID, uid, id);
    }

    @Override
    public int updateSpendingEntryLabelEncByUserIdAndIdAndRevision(String labelEnc, long uid, long id, long version) {
        return db.update(UPDATE_SPENDING_ENTRY_LABEL_ENC_BY_USER_ID_AND_ID_AND_REVISION, labelEnc, uid, id, version);
    }

    @Override
    public Long lockAppUserById(long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public int updateSpendingEntryRevisionByUserIdAndId(String sql, Object value, long uid, long id) {
        return db.update("update spending_entry set revision=revision+1,"+sql+" where user_id=? and id=?", value, uid, id);
    }

    @Override
    public List<SpendingTrip> findSpendingTripByUserId(long user) {
        return db.query(FIND_SPENDING_TRIP_BY_USER_ID, (rs, i) -> new SpendingTrip(rs.getLong(1), crypto.decryptText(rs.getString(2)), rs.getBoolean(3)), user);
    }

    @Override
    public int deleteFinanceProposalByUserId(long from, long to) {
        return db.update(DELETE_FINANCE_PROPOSAL_BY_USER_ID, from, to);
    }

    @Override
    public int updateFinanceWalletUserIdIsDefaultByUserId(long to, long from) {
        return db.update(UPDATE_FINANCE_WALLET_USER_ID_IS_DEFAULT_BY_USER_ID, to, from);
    }

    @Override
    public int deletePersonalContextByUserId(long from, long to) {
        return db.update(DELETE_PERSONAL_CONTEXT_BY_USER_ID, from, to);
    }

    @Override
    public int deletePersonalReceiptByUserId(long from, long to) {
        return db.update(DELETE_PERSONAL_RECEIPT_BY_USER_ID, from, to);
    }

    @Override
    public int updatePersonalItemUserIdByUserId(long to, long from) {
        return db.update(UPDATE_PERSONAL_ITEM_USER_ID_BY_USER_ID, to, from);
    }

    @Override
    public int updateSpendingTripUserIdActiveByUserId(long to, long from) {
        return db.update(UPDATE_SPENDING_TRIP_USER_ID_ACTIVE_BY_USER_ID, to, from);
    }

    @Override
    public int updateSpendingEntryUserIdByUserId(long to, long from) {
        return db.update(UPDATE_SPENDING_ENTRY_USER_ID_BY_USER_ID, to, from);
    }

    @Override
    public int deleteConversationFocusByUserId(long from, long to) {
        return db.update(DELETE_CONVERSATION_FOCUS_BY_USER_ID, from, to);
    }

    @Override
    public int deleteFinanceSessionByUserId(long from, long to) {
        return db.update(DELETE_FINANCE_SESSION_BY_USER_ID, from, to);
    }

    @Override
    public int run(String table, long to, long from) {
        return db.update("update "+table+" set user_id=? where user_id=?", to, from);
    }

    @Override
    public int updatePersonalDebtUserIdByUserId(long to, long from) {
        return db.update(UPDATE_PERSONAL_DEBT_USER_ID_BY_USER_ID, to, from);
    }

    @Override
    public int updateSpendingEntryRevisionAmountByUserIdAndId(long amount, long uid, long id) {
        return db.update(UPDATE_SPENDING_ENTRY_REVISION_AMOUNT_BY_USER_ID_AND_ID, amount, uid, id);
    }

    @Override
    public List<EntryView> findLatestEntries(long uid, int limit) {
        return db.query("select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and refund_of is null order by id desc limit ?",
                (rs, i) -> new EntryView(rs.getLong(1), crypto.decryptText(rs.getString(2)), rs.getLong(3), rs.getBoolean(4), rs.getDate(5)
                        .toLocalDate()), uid, limit);
    }
}
