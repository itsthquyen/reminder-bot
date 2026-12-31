package vn.botnhacviec.usualentry.repository.impl;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.usualentry.dto.PastEntry;
import vn.botnhacviec.usualentry.dto.ShownButtons;
import vn.botnhacviec.usualentry.repository.UsualEntryRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.usualentry.constants.UsualEntryConstants.SEPARATOR;

@Repository
public class UsualEntryRepositoryImpl implements UsualEntryRepository {

    private static final String TYPED = "select e.id,e.spent_on,e.label_enc,e.amount from spending_entry e where e.user_id=? and e.is_income=false "
            + "and e.refund_of is null and e.bill_id is null and e.transfer_id is null and e.recurring_id is null "
            + "and not exists(select 1 from auto_entry a where a.entry_id=e.id and a.by_bot=true)";
    private static final String BETWEEN = TYPED + " and e.spent_on>=? and e.spent_on<=? order by e.spent_on desc,e.id desc";
    private static final String ONE = TYPED + " and e.id=?";
    private static final String BUTTONS = "select shown_enc,told_on,hidden from usual_keyboard where user_id=?";
    private static final String UPDATE = "update usual_keyboard set shown_enc=?,told_on=?,hidden=? where user_id=?";
    private static final String INSERT = "insert into usual_keyboard(shown_enc,told_on,hidden,user_id) values(?,?,?,?)";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final RowMapper<PastEntry> entry;

    public UsualEntryRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
        this.entry = (rs, n) -> new PastEntry(rs.getLong(1), rs.getObject(2, LocalDate.class), crypto.decryptText(rs.getString(3)), rs.getLong(4));
    }

    @Override
    public List<PastEntry> findTyped(long userId, LocalDate from, LocalDate to) {
        return db.query(BETWEEN, entry, userId, from, to);
    }

    @Override
    public Optional<PastEntry> findTyped(long userId, long id) {
        return db.query(ONE, entry, userId, id).stream().findFirst();
    }

    @Override
    public ShownButtons buttons(long userId) {
        return db.query(BUTTONS, (rs, n) -> new ShownButtons(texts(rs.getString(1)), rs.getObject(2, LocalDate.class), rs.getBoolean(3)), userId)
                .stream().findFirst().orElse(ShownButtons.NONE);
    }

    private List<String> texts(String stored) {
        return stored == null ? List.of() : List.of(crypto.decryptText(stored).split(SEPARATOR));
    }

    @Override
    public void saveButtons(long userId, ShownButtons buttons) {
        String stored = buttons.texts().isEmpty() ? null : crypto.encryptText(String.join(SEPARATOR, buttons.texts()));
        if (db.update(UPDATE, stored, buttons.toldOn(), buttons.hidden(), userId) > 0) return;
        try {
            db.update(INSERT, stored, buttons.toldOn(), buttons.hidden(), userId);
        } catch (DuplicateKeyException e) {
            db.update(UPDATE, stored, buttons.toldOn(), buttons.hidden(), userId);
        }
    }
}
