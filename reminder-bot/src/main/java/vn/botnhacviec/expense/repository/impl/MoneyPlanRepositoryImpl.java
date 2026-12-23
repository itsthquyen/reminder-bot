package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.dto.DebtEventUndo;
import vn.botnhacviec.expense.dto.SharedBillRow;
import vn.botnhacviec.expense.repository.MoneyPlanRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Repository
public class MoneyPlanRepositoryImpl implements MoneyPlanRepository {

    private static final String FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE =
            "select id from spending_trip where user_id=? and active=true";
    private static final String FIND_DEBT_EVENT_BY_DEBT_ID_AND_ID =
            """
            select e.id,e.debt_id,e.before_vnd,e.after_vnd,d.revision,d.creditor_enc
            from debt_event e join personal_debt d on d.id=e.debt_id and d.user_id=e.user_id
            where e.user_id=? and e.bill_id=? and e.kind='ADVANCE' and d.receivable=true
            and d.closed=false and d.amount=e.after_vnd
            and not exists(select 1 from debt_event n where n.debt_id=e.debt_id and n.id>e.id)
            """;
    private static final String UPDATE_SHARED_BILL_REVERSED_AT_BY_ID_AND_USER_ID_AND_REVERSED_AT =
            "update shared_bill set reversed_at=? where id=? and user_id=? and reversed_at is null";
    private static final String DELETE_SPENDING_ENTRY_BY_USER_ID_AND_BILL_ID_AND_AMOUNT =
            "delete from spending_entry where user_id=? and bill_id=? and amount=?";
    private static final String UPDATE_PERSONAL_DEBT_AMOUNT_CLOSED_BY_USER_ID_AND_ID_AND_REVISION =
            "update personal_debt set amount=?,closed=?,revision=revision+1 where user_id=? and id=? and revision=?";
    private static final String INSERT_DEBT_EVENT =
            "insert into debt_event(user_id,debt_id,bill_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of) values(?,?,?,'VOID_ADVANCE',?,?,0,?,?,?)";
    private static final String INSERT_SHARED_BILL =
            "insert into shared_bill(user_id,wallet_id,trip_id,label_enc,booked_on,total,own_share) values(?,?,?,?,?,?,?)";
    private static final String FIND_SHARED_BILL_BY_USER_ID =
            "select max(id) from shared_bill where user_id=?";
    private static final String UPDATE_DEBT_EVENT_BILL_ID_KIND_BY_USER_ID_AND_DEBT_ID =
            "update debt_event set bill_id=?,kind='ADVANCE' where id=(select max(id) from debt_event where user_id=? and debt_id=?)";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,trip_id,wallet_id,bill_id,spent_on,label_enc,is_income,amount,category_override) values(?,?,?,?,?,?,?,?,?)";
    private static final String FIND_WALLET_TRANSFER_BY_USER_ID =
            """
                select t.booked_on,a.name_enc,b.name_enc,t.amount,coalesce(e.amount,0) from wallet_transfer t
                join finance_wallet a on a.id=t.source_id join finance_wallet b on b.id=t.destination_id
                left join spending_entry e on e.transfer_id=t.id
                where t.user_id=? order by t.id desc limit 15
                """;
    private static final String FIND_SHARED_BILL_BY_USER_ID2 =
            """
                select b.id,b.booked_on,b.label_enc,b.total,b.own_share,b.reversed_at from shared_bill b where user_id=? order by id desc limit 10
                """;

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public MoneyPlanRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<Long> findSpendingTripByUserIdAndActive(long uid) {
        return db.queryForList(FIND_SPENDING_TRIP_BY_USER_ID_AND_ACTIVE, Long.class, uid);
    }

    @Override
    public List<DebtEventUndo> findDebtEventByDebtIdAndId(long uid, long id) {
        return db.query(FIND_DEBT_EVENT_BY_DEBT_ID_AND_ID, (r,i)->new DebtEventUndo(r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getLong(5),
                crypto.decryptText(r.getString(6))), uid, id);
    }

    @Override
    public int updateSharedBillReversedAtByIdAndUserIdAndReversedAt(long now, long id, long uid) {
        return db.update(UPDATE_SHARED_BILL_REVERSED_AT_BY_ID_AND_USER_ID_AND_REVERSED_AT, now, id, uid);
    }

    @Override
    public int deleteSpendingEntryByUserIdAndBillIdAndAmount(long uid, long id, long amount) {
        return db.update(DELETE_SPENDING_ENTRY_BY_USER_ID_AND_BILL_ID_AND_AMOUNT, uid, id, amount);
    }

    @Override
    public int updatePersonalDebtAmountClosedByUserIdAndIdAndRevision(long amount, boolean closed, long uid, long id, long revision) {
        return db.update(UPDATE_PERSONAL_DEBT_AMOUNT_CLOSED_BY_USER_ID_AND_ID_AND_REVISION, amount, closed, uid, id, revision);
    }

    @Override
    public int insertDebtEvent(long uid, long debtId, long id, long beforeVnd, long afterVnd, LocalDate occurredOn, long now, long reversalOf) {
        return db.update(INSERT_DEBT_EVENT, uid, debtId, id, beforeVnd, afterVnd, occurredOn, now, reversalOf);
    }

    @Override
    public int insertSharedBill(long uid, Long walletId, Long tripId, String labelEnc, LocalDate today, long total, long own) {
        return db.update(INSERT_SHARED_BILL, uid, walletId, tripId, labelEnc, today, total, own);
    }

    @Override
    public Long findSharedBillByUserId(long uid) {
        return db.queryForObject(FIND_SHARED_BILL_BY_USER_ID, Long.class, uid);
    }

    @Override
    public int updateDebtEventBillIdKindByUserIdAndDebtId(long bill, long uid, long id) {
        return db.update(UPDATE_DEBT_EVENT_BILL_ID_KIND_BY_USER_ID_AND_DEBT_ID, bill, uid, id);
    }

    @Override
    public int insertSpendingEntry(long uid, Long tripId, Long walletId, Long bill, LocalDate spentOn, String labelEnc, boolean isIncome, long amount, Object categoryOverride) {
        return db.update(INSERT_SPENDING_ENTRY, uid, tripId, walletId, bill, spentOn, labelEnc, isIncome, amount, categoryOverride);
    }

    @Override
    public List<String> findWalletTransferByUserId(long uid) {
        return db.query(FIND_WALLET_TRANSFER_BY_USER_ID, (r,i)->MoneyPlanMessages.PHI_2.formatted(DAY.format(r.getObject(1,LocalDate.class)), crypto.decryptText(r.getString(2)), crypto.decryptText(r.getString(3)), money(r.getLong(4)), money(r.getLong(5))), uid);
    }

    @Override
    public List<String> findSharedBillByUserId2(long uid) {
        return db.query(FIND_SHARED_BILL_BY_USER_ID2, (r,i)->MoneyPlanMessages.TONG_UNG.formatted((r.getObject(6)==null?"":MoneyPlanMessages.HISTORY_TEXT), r.getLong(1), DAY.format(r.getObject(2,LocalDate.class)), crypto.decryptText(r.getString(3)), money(r.getLong(4)), money(r.getLong(4)-r.getLong(5))), uid);
    }

    @Override
    public List<SharedBillRow> findLatestSharedBill(long uid, Long id) {
        String sql = "select id,total,own_share,wallet_id,label_enc from shared_bill where user_id=? and reversed_at is null"
                + (id == null ? "" : " and id=?") + " order by id desc limit 1";
        return db.query(sql, (rs, i) -> new SharedBillRow(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getObject(4, Long.class),
                crypto.decryptText(rs.getString(5))), id == null ? new Object[]{uid} : new Object[]{uid, id});
    }
}
