package vn.botnhacviec.autoledger.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.autoledger.constants.AutoSource;
import vn.botnhacviec.autoledger.dto.AutoRow;
import vn.botnhacviec.autoledger.dto.LedgerMatch;
import vn.botnhacviec.autoledger.repository.AutoEntryRepository;
import vn.botnhacviec.common.service.CryptoService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class AutoEntryRepositoryImpl implements AutoEntryRepository {

    private static final String MATCH = "select e.id,e.spent_on,e.label_enc from spending_entry e";
    private static final String BETWEEN = " and e.spent_on between ? and ? order by e.id desc";
    private static final String FIND_TYPED = MATCH + " where e.user_id=? and e.amount=? and e.is_income=? and e.refund_of is null and e.transfer_id is null"
            + " and e.recurring_id is null and not exists(select 1 from auto_entry a where a.entry_id=e.id)" + BETWEEN;
    private static final String FIND_FIXED = MATCH + " join auto_entry a on a.entry_id=e.id where e.user_id=? and e.amount=? and a.source='FIXED'"
            + " and a.on_bank=false" + BETWEEN;
    private static final String FIND_BANKED = MATCH + " join auto_entry a on a.entry_id=e.id where e.user_id=? and e.amount=? and a.source='BANK'"
            + " and e.is_income=false and e.recurring_id is null" + BETWEEN;
    private static final String INSERT = "insert into auto_entry(entry_id,user_id,source,bank,by_bot,on_bank,twin_id,told_on) values(?,?,?,?,?,?,?,?)";
    private static final String SAVE_ON_BANK = "update auto_entry set on_bank=true,bank=? where entry_id=?";
    private static final String SAVE_TWIN = "update auto_entry set twin_id=? where entry_id=?";
    private static final String DELETE = "delete from auto_entry where user_id=? and entry_id=?";
    private static final String SELECT = "select a.entry_id,a.source,a.bank,a.by_bot,a.on_bank,e.spent_on,e.amount,e.is_income,e.label_enc,e.category_override,"
            + "e.recurring_id,t.id,t.spent_on,t.label_enc,a.told_on from auto_entry a join spending_entry e on e.id=a.entry_id"
            + " left join spending_entry t on t.id=a.twin_id where a.user_id=?";
    private static final String ORDER = " order by a.entry_id";
    private static final String FIND_UNTOLD = SELECT + " and a.told_on is null" + ORDER;
    private static final String FIND_TOLD = SELECT + " and a.told_on=?" + ORDER;
    private static final String FIND_BANKED_SINCE = SELECT + " and a.source='BANK' and a.by_bot=true and e.spent_on>=?" + ORDER;
    private static final String FIND = SELECT + " and a.entry_id=?";
    private static final String SAVE_TOLD = "update auto_entry set told_on=? where user_id=? and told_on is null";
    private static final String USERS_WITH_UNTOLD = "select distinct user_id from auto_entry where told_on is null";
    private static final String LAST_TABLE = "select max(told_on) from auto_entry where user_id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final RowMapper<LedgerMatch> match;
    private final RowMapper<AutoRow> row;

    public AutoEntryRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
        this.match = (rs, i) -> new LedgerMatch(rs.getLong(1), rs.getObject(2, LocalDate.class), crypto.decryptText(rs.getString(3)));
        this.row = (rs, i) -> new AutoRow(rs.getLong(1), AutoSource.valueOf(rs.getString(2)), rs.getString(3), rs.getBoolean(4), rs.getBoolean(5),
                rs.getObject(6, LocalDate.class), rs.getLong(7), rs.getBoolean(8), crypto.decryptText(rs.getString(9)), rs.getString(10),
                rs.getObject(11, Long.class), rs.getObject(12) == null ? null
                : new LedgerMatch(rs.getLong(12), rs.getObject(13, LocalDate.class), crypto.decryptText(rs.getString(14))),
                rs.getObject(15, LocalDate.class));
    }

    @Override
    public List<LedgerMatch> findTyped(long userId, long amount, boolean income, LocalDate from, LocalDate to) {
        return db.query(FIND_TYPED, match, userId, amount, income, from, to);
    }

    @Override
    public List<LedgerMatch> findFixed(long userId, long amount, LocalDate from, LocalDate to) {
        return db.query(FIND_FIXED, match, userId, amount, from, to);
    }

    @Override
    public List<LedgerMatch> findBanked(long userId, long amount, LocalDate from, LocalDate to) {
        return db.query(FIND_BANKED, match, userId, amount, from, to);
    }

    @Override
    public void insert(long userId, long entryId, AutoSource source, String bank, boolean byBot, boolean onBank, Long twinId, LocalDate toldOn) {
        db.update(INSERT, entryId, userId, source.name(), bank, byBot, onBank, twinId, toldOn);
    }

    @Override
    public void saveOnBank(long entryId, String bank) {
        db.update(SAVE_ON_BANK, bank, entryId);
    }

    @Override
    public void saveTwin(long entryId, Long twinId) {
        db.update(SAVE_TWIN, twinId, entryId);
    }

    @Override
    public void delete(long userId, long entryId) {
        db.update(DELETE, userId, entryId);
    }

    @Override
    public List<AutoRow> findUntold(long userId) {
        return db.query(FIND_UNTOLD, row, userId);
    }

    @Override
    public List<AutoRow> findTold(long userId, LocalDate day) {
        return db.query(FIND_TOLD, row, userId, day);
    }

    @Override
    public List<AutoRow> findBankedSince(long userId, LocalDate from) {
        return db.query(FIND_BANKED_SINCE, row, userId, from);
    }

    @Override
    public Optional<AutoRow> find(long userId, long entryId) {
        return db.query(FIND, row, userId, entryId).stream().findFirst();
    }

    @Override
    public void saveTold(long userId, LocalDate day) {
        db.update(SAVE_TOLD, day, userId);
    }

    @Override
    public List<Long> findUsersWithUntold() {
        return db.queryForList(USERS_WITH_UNTOLD, Long.class);
    }

    @Override
    public Optional<LocalDate> findLastTable(long userId) {
        return Optional.ofNullable(db.queryForObject(LAST_TABLE, LocalDate.class, userId));
    }
}
