package vn.botnhacviec.budget.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.budget.repository.BudgetExclusionRepository;

@Repository
public class BudgetExclusionRepositoryImpl implements BudgetExclusionRepository {

    private static final String INSERT = "insert into budget_excluded_entry(entry_id,user_id) select id,user_id from spending_entry where id=? and user_id=?";
    private static final String DELETE = "delete from budget_excluded_entry where entry_id=? and user_id=?";

    private final JdbcTemplate db;

    public BudgetExclusionRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public void insert(long userId, long entryId) {
        db.update(INSERT, entryId, userId);
    }

    @Override
    public int delete(long userId, long entryId) {
        return db.update(DELETE, entryId, userId);
    }
}
