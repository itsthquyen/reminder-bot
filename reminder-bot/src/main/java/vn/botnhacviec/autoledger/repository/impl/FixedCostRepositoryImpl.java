package vn.botnhacviec.autoledger.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.autoledger.dto.FixedCost;
import vn.botnhacviec.autoledger.dto.FixedPlan;
import vn.botnhacviec.autoledger.repository.FixedCostRepository;
import vn.botnhacviec.common.service.CryptoService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class FixedCostRepositoryImpl implements FixedCostRepository {

    private static final String SELECT = "select p.id,p.user_id,p.title_enc,p.amount,p.cycle_day,"
            + "(select max(e.recurring_period) from spending_entry e where e.recurring_id=p.id),"
            + "f.from_period,f.told_period,f.done_period,f.once_period,f.once_amount from personal_item p left join fixed_cost f on f.item_id=p.id"
            + " where p.kind='BILL'";
    private static final String FIND = SELECT + " and p.user_id=? order by p.cycle_day,p.id";
    private static final String FIND_ONE = SELECT + " and p.user_id=? and p.id=?";
    private static final String FIND_AUTO = SELECT + " and f.item_id is not null order by p.user_id,p.id";
    private static final String DELETE = "delete from fixed_cost where user_id=? and item_id=?";
    private static final String INSERT = "insert into fixed_cost(item_id,user_id,from_period) values(?,?,?)";
    private static final String SAVE_ONCE = "update fixed_cost set once_period=?,once_amount=? where item_id=?";
    private static final String CLAIM_TOLD = "update fixed_cost set told_period=? where item_id=? and (told_period is null or told_period<?)";
    private static final String CLAIM_DONE = "update fixed_cost set done_period=? where item_id=? and (done_period is null or done_period<?)";

    private final JdbcTemplate db;
    private final RowMapper<FixedCost> row;

    public FixedCostRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.row = (rs, i) -> {
            LocalDate from = rs.getObject(7, LocalDate.class);
            return new FixedCost(rs.getLong(1), rs.getLong(2), crypto.decryptText(rs.getString(3)), rs.getLong(4), rs.getInt(5),
                    rs.getObject(6, LocalDate.class), from == null ? null : new FixedPlan(from, rs.getObject(8, LocalDate.class),
                    rs.getObject(9, LocalDate.class), rs.getObject(10, LocalDate.class), rs.getObject(11, Long.class)));
        };
    }

    @Override
    public List<FixedCost> find(long userId) {
        return db.query(FIND, row, userId);
    }

    @Override
    public Optional<FixedCost> find(long userId, long itemId) {
        return db.query(FIND_ONE, row, userId, itemId).stream().findFirst();
    }

    @Override
    public List<FixedCost> findAuto() {
        return db.query(FIND_AUTO, row);
    }

    @Override
    public void save(long userId, long itemId, LocalDate from) {
        delete(userId, itemId);
        db.update(INSERT, itemId, userId, from);
    }

    @Override
    public void delete(long userId, long itemId) {
        db.update(DELETE, userId, itemId);
    }

    @Override
    public void saveOnce(long itemId, LocalDate period, long amount) {
        db.update(SAVE_ONCE, period, amount, itemId);
    }

    @Override
    public boolean claimTold(long itemId, LocalDate period) {
        return db.update(CLAIM_TOLD, period, itemId, period) == 1;
    }

    @Override
    public boolean claimDone(long itemId, LocalDate period) {
        return db.update(CLAIM_DONE, period, itemId, period) == 1;
    }
}
