package vn.botnhacviec.bankstatement.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.bankstatement.repository.StatementEntryRepository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Repository
public class StatementEntryRepositoryImpl implements StatementEntryRepository {

    private static final String COUNT_SIMILAR =
            "select count(*) from spending_entry where user_id=? and amount=? and is_income=? and spent_on between ? and ?";
    private static final String INSERT =
            "insert into spending_entry(user_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?)";
    private static final String INSERT_REFUND =
            "insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id,refund_of) select user_id,trip_id,?,?,label_enc,false,category_override,wallet_id,id from spending_entry where user_id=? and id=?";
    private static final String DELETE_REFUNDS = "delete from spending_entry where user_id=? and refund_of=?";
    private static final String DELETE = "delete from spending_entry where user_id=? and id=?";
    private static final String CHANGE_CATEGORY = "update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=?";
    private static final String ID = "id";

    private final JdbcTemplate db;

    public StatementEntryRepositoryImpl(JdbcTemplate db) {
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
        return key.getKey().longValue();
    }

    @Override
    public int delete(long userId, List<Long> entryIds) {
        // Khoản hoàn tiền ghi sau khoản mua, nên xóa từ mã lớn về mã nhỏ để đếm đủ
        int removed = 0;
        for (long id : entryIds.stream().sorted(Comparator.reverseOrder()).toList()) removed += db.update(DELETE_REFUNDS, userId, id) + db.update(DELETE, userId, id);
        return removed;
    }

    @Override
    public int changeCategory(long userId, List<Long> entryIds, String category) {
        return entryIds.stream().mapToInt(id -> db.update(CHANGE_CATEGORY, category, userId, id)).sum();
    }
}
