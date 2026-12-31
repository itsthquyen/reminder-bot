package vn.botnhacviec.feedback.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.feedback.constants.NoteKind;
import vn.botnhacviec.feedback.dto.OwnerNote;
import vn.botnhacviec.feedback.repository.OwnerNoteRepository;

import java.util.List;

@Repository
public class OwnerNoteRepositoryImpl implements OwnerNoteRepository {

    private static final String INSERT = "insert into owner_note(user_id,kind,text_enc,created_at) values(?,?,?,?)";
    private static final String COUNT = "select count(*) from owner_note where user_id=? and created_at>=?";
    private static final String LATEST = "select id,user_id,kind,text_enc,created_at from owner_note order by id desc limit ?";
    private static final String DELETE_BEFORE = "delete from owner_note where created_at<?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public OwnerNoteRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public void insert(long userId, NoteKind kind, String text, long now) {
        db.update(INSERT, userId, kind.name(), crypto.encryptText(text), now);
    }

    @Override
    public int countSince(long userId, long since) {
        return db.queryForObject(COUNT, Integer.class, userId, since);
    }

    @Override
    public List<OwnerNote> findLatest(int limit) {
        return db.query(LATEST, (rs, n) -> new OwnerNote(rs.getLong(1), rs.getLong(2), NoteKind.valueOf(rs.getString(3)),
                crypto.decryptText(rs.getString(4)), rs.getLong(5)), limit);
    }

    @Override
    public void deleteBefore(long moment) {
        db.update(DELETE_BEFORE, moment);
    }
}
