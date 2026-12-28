package vn.botnhacviec.debt.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.dto.DebtEventView;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.repository.DebtLedgerRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

@Repository
public class DebtLedgerRepositoryImpl implements DebtLedgerRepository {

    private static final String FIND_PERSONAL_DEBT_BY_USER_ID =
            "select id,creditor_enc,amount,revision,closed,receivable from personal_debt where user_id=? order by id";
    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String INSERT_PERSONAL_DEBT =
            "insert into personal_debt(user_id,creditor_enc,amount,receivable) values(?,?,?,?)";
    private static final String FIND_PERSONAL_DEBT_BY_USER_ID2 =
            "select max(id) from personal_debt where user_id=?";
    private static final String INSERT_DEBT_EVENT =
            "insert into debt_event(user_id,debt_id,kind,before_vnd,after_vnd,created_at,occurred_on) values(?,?,'OPENING',0,?,?,?)";
    private static final String UPDATE_PERSONAL_DEBT_CLOSED_AMOUNT_BY_USER_ID_AND_ID =
            "update personal_debt set closed=?,amount=?,revision=revision+1 where user_id=? and id=?";
    private static final String UPDATE_REMINDER_STATUS_BY_USER_ID_AND_DEBT_ID_AND_STATUS =
            "update reminder set status='CANCELLED' where user_id=? and debt_id=? and status='PENDING'";
    private static final String INSERT_DEBT_EVENT2 =
            "insert into debt_event(user_id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of,request_key,wallet_id)"
            + " values(?,?,?,?,?,?,?,?,?,?,?)";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public DebtLedgerRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<DebtView> findPersonalDebtByUserId(long uid) {
        return db.query(FIND_PERSONAL_DEBT_BY_USER_ID,
                (rs,i)->new DebtView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getBoolean(5)?0:rs.getLong(3),rs.getLong(4),
                rs.getBoolean(6)), uid);
    }

    @Override
    public List<DebtEventView> findDebtEventByUserId(String clause, Object[] userId) {
        return db.query("select id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of,wallet_id,bill_id from debt_event where user_id=? "
                        +clause+" order by id desc limit 50", (rs,i)->new DebtEventView(rs.getLong(1),rs.getLong(2),rs.getString(3),
                                rs.getLong(4),rs.getLong(5),rs.getLong(6),
                        rs.getObject(7,LocalDate.class),rs.getLong(8),rs.getObject(9,Long.class),rs.getObject(10,Long.class),
                                rs.getObject(11,Long.class)), userId);
    }

    @Override
    public Long lockAppUserById(long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public int insertPersonalDebt(long uid, String creditorEnc, long value, boolean receivable) {
        return db.update(INSERT_PERSONAL_DEBT, uid, creditorEnc, value, receivable);
    }

    @Override
    public Long findPersonalDebtByUserId2(long uid) {
        return db.queryForObject(FIND_PERSONAL_DEBT_BY_USER_ID2, Long.class, uid);
    }

    @Override
    public int insertDebtEvent(long uid, long id, long value, long createdAt, LocalDate date) {
        return db.update(INSERT_DEBT_EVENT, uid, id, value, createdAt, date);
    }

    @Override
    public Long sumDebtEventByUserIdAndReceivableAndOccurredOn(LocalDate from, Object [] userId) {
        return db.queryForObject("select coalesce(sum(e.paid),0) from debt_event e join personal_debt d on d.id=e.debt_id and "
                + "d.user_id=e.user_id where e.user_id=? and d.receivable=?"
                +(from==null?"":" and occurred_on>=? and occurred_on<?"), Long.class, userId);
    }

    @Override
    public int updatePersonalDebtClosedAmountByUserIdAndId(boolean closed, long amount, long uid, long id) {
        return db.update(UPDATE_PERSONAL_DEBT_CLOSED_AMOUNT_BY_USER_ID_AND_ID, closed, amount, uid, id);
    }

    @Override
    public int updateReminderStatusByUserIdAndDebtIdAndStatus(long uid, long id) {
        return db.update(UPDATE_REMINDER_STATUS_BY_USER_ID_AND_DEBT_ID_AND_STATUS, uid, id);
    }

    @Override
    public int insertDebtEvent2(long uid, long id, String kind, long before, long after, long paid, LocalDate date, long createdAt,
            Long reversal, Object requestKey, Long wallet) {
        return db.update(INSERT_DEBT_EVENT2, uid, id, kind, before, after, paid, date, createdAt, reversal, requestKey, wallet);
    }

    @Override
    public List<DebtPaymentTotal> sumPaymentsByPerson(long uid, boolean receivable, LocalDate from, LocalDate until) {
        String sql = "select d.creditor_enc, p.total from personal_debt d join (select debt_id,sum(paid) total from debt_event where user_id=?"
                + (from == null ? "" : " and occurred_on>=? and occurred_on<?")
                + " group by debt_id having sum(paid)>0) p on p.debt_id=d.id where d.user_id=? and d.receivable=? order by p.total desc,d.id";
        return db.query(sql, (rs, i) -> new DebtPaymentTotal(crypto.decryptText(rs.getString(1)), rs.getLong(2)),
                from == null ? new Object[]{uid, uid, receivable} : new Object[]{uid, from, until, uid, receivable});
    }
}
