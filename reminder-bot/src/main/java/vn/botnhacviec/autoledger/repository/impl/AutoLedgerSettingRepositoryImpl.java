package vn.botnhacviec.autoledger.repository.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.autoledger.repository.AutoLedgerSettingRepository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class AutoLedgerSettingRepositoryImpl implements AutoLedgerSettingRepository {

    private static final String BANK_ON = "select bank_on from auto_ledger_setting where user_id=?";
    private static final String SAVE_BANK = "update auto_ledger_setting set bank_on=? where user_id=?";
    private static final String INSERT = "insert into auto_ledger_setting(user_id,bank_on,last_table_on) values(?,?,?)";
    private static final String FIND_BANK_ON = "select user_id from auto_ledger_setting where bank_on=true";
    private static final String CLAIM = "update auto_ledger_setting set last_table_on=? where user_id=? and (last_table_on is null or last_table_on<?)";
    private static final String COUNT = "select count(*) from auto_ledger_setting where user_id=?";

    private final JdbcTemplate db;

    public AutoLedgerSettingRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public boolean bankOn(long userId) {
        return db.queryForList(BANK_ON, Boolean.class, userId).contains(true);
    }

    @Override
    public void saveBank(long userId, boolean on) {
        if (db.update(SAVE_BANK, on, userId) == 0) db.update(INSERT, userId, on, null);
    }

    @Override
    public List<Long> findBankOn() {
        return db.queryForList(FIND_BANK_ON, Long.class);
    }

    @Override
    public boolean claimTable(long userId, LocalDate day) {
        if (db.update(CLAIM, day, userId, day) == 1) return true;
        if (db.queryForObject(COUNT, Integer.class, userId) > 0) return false;
        try {
            return db.update(INSERT, userId, false, day) == 1;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
}
