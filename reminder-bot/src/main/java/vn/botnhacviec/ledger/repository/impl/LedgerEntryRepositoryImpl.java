package vn.botnhacviec.ledger.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Repository
public class LedgerEntryRepositoryImpl implements LedgerEntryRepository {

    private static final String COUNT_SIMILAR =
            "select count(*) from spending_entry where user_id=? and amount=? and is_income=? and spent_on between ? and ?";
    private static final String INSERT =
            "insert into spending_entry(user_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?)";
    private static final String INSERT_REFUND =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,refund_of) "
            + "select user_id,trip_id,?,?,label_enc,false,category_override,wallet_id,id from spending_entry where user_id=? and id=?";
    private static final String DELETE_REFUNDS = "delete from spending_entry where user_id=? and refund_of=?";
    private static final String DELETE = "delete from spending_entry where user_id=? and id=?";
    private static final String CHANGE_CATEGORY = "update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=?";
    private static final String INSERT_RECURRING =
            "insert into spending_entry(user_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,recurring_id,recurring_period)"
            + " values(?,?,?,?,false,?,?,?,?)";
    private static final String DELETE_RECURRING = "delete from spending_entry where user_id=? and recurring_id=? and recurring_period=?";
    private static final String ATTACH_RECURRING =
            "update spending_entry set recurring_id=?,recurring_period=?,label_enc=coalesce(cast(? as varchar(2000)),label_enc),"
            + "category_override=coalesce(cast(? as varchar(40)),category_override),revision=revision+1 where user_id=? and id=? and recurring_id is null";
    private static final String INSERT_TRANSFER_FEE =
            "insert into spending_entry(user_id,wallet_id,transfer_id,amount,spent_on,is_income,label_enc) values(?,?,?,?,?,false,?)";
    private static final String ID = "id";

    private final JdbcTemplate db;

    public LedgerEntryRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public boolean similarExists(long userId, long amount, boolean income, LocalDate from, LocalDate to) {
        Long found = db.queryForObject(COUNT_SIMILAR, Long.class, userId, amount, income, Date.valueOf(from), Date.valueOf(to));
        return found != null && found > 0;
    }

    @Override
    public long insert(long userId, LocalDate day, long amount, String labelEnc, boolean income, String category, Long walletId) {
        return insertReturningId(INSERT, userId, Date.valueOf(day), amount, labelEnc, income, category, walletId);
    }

    @Override
    public long insertRefund(long userId, LocalDate day, long amount, long entryId) {
        return insertReturningId(INSERT_REFUND, Date.valueOf(day), amount, userId, entryId);
    }

    private long insertReturningId(String sql, Object... values) {
        var key = new GeneratedKeyHolder();
        db.update(connection -> {
            var statement = connection.prepareStatement(sql, new String[]{ID});
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement;
        }, key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    @Override
    public int delete(long userId, List<Long> entryIds) {
        // Khoản hoàn tiền ghi sau khoản mua, nên xóa từ mã lớn về mã nhỏ để đếm đủ
        int removed = 0;
        for (long id : entryIds.stream().sorted(Comparator.reverseOrder()).toList()) removed += db.update(DELETE_REFUNDS, userId, id)
                + db.update(DELETE, userId, id);
        return removed;
    }

    @Override
    public int changeCategory(long userId, List<Long> entryIds, String category) {
        return entryIds.stream().mapToInt(id -> db.update(CHANGE_CATEGORY, category, userId, id)).sum();
    }

    @Override
    public int deleteOne(long userId, long entryId) {
        return db.update(DELETE, userId, entryId);
    }

    @Override
    public long insertRecurring(long userId, LocalDate day, long amount, String labelEnc, String category, Long walletId, long itemId, LocalDate period) {
        return insertReturningId(INSERT_RECURRING, userId, Date.valueOf(day), amount, labelEnc, category, walletId, itemId, Date.valueOf(period));
    }

    @Override
    public int deleteRecurring(long userId, long itemId, LocalDate period) {
        return db.update(DELETE_RECURRING, userId, itemId, period);
    }

    @Override
    public int attachRecurring(long userId, long entryId, String labelEnc, String category, long itemId, LocalDate period) {
        return db.update(ATTACH_RECURRING, itemId, period, labelEnc, category, userId, entryId);
    }

    @Override
    public void insertTransferFee(long userId, long walletId, long transferId, long fee, LocalDate day, String labelEnc) {
        db.update(INSERT_TRANSFER_FEE, userId, walletId, transferId, fee, day, labelEnc);
    }
}
