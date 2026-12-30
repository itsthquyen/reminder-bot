package vn.botnhacviec.expense.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.EntryChange;
import vn.botnhacviec.expense.repository.EntryQuickActionRepository;

import java.sql.Date;

@Repository
public class EntryQuickActionRepositoryImpl implements EntryQuickActionRepository {

    private static final String LOCK_USER = "select id from app_user where id=? for update";
    private static final String SET_CATEGORY =
            "update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=? and revision=? and is_income=false";
    private static final String REPLACE =
            "update spending_entry set amount=?,label_enc=?,category_override=?,revision=revision+1 where user_id=? and id=? and revision=?";
    private static final String REPLACE_WITH_DAY =
            "update spending_entry set amount=?,label_enc=?,category_override=?,spent_on=?,revision=revision+1 where user_id=? and id=? and revision=?";
    private static final String DELETE = "delete from spending_entry where user_id=? and id=? and revision=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public EntryQuickActionRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public void lockUser(long uid) {
        db.queryForObject(LOCK_USER, Long.class, uid);
    }

    @Override
    public int setCategory(long uid, long id, long revision, String category) {
        return db.update(SET_CATEGORY, category, uid, id, revision);
    }

    @Override
    public int replace(long uid, long id, long revision, EntryChange change) {
        String label = crypto.encryptText(change.label());
        return change.day() == null ? db.update(REPLACE, change.amount(), label, change.category(), uid, id, revision)
                : db.update(REPLACE_WITH_DAY, change.amount(), label, change.category(), Date.valueOf(change.day()), uid, id, revision);
    }

    @Override
    public int delete(long uid, long id, long revision) {
        return db.update(DELETE, uid, id, revision);
    }
}
