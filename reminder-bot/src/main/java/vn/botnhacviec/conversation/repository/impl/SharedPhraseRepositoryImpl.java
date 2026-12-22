package vn.botnhacviec.conversation.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.dto.SharedPhrase;
import vn.botnhacviec.conversation.repository.SharedPhraseRepository;

import java.time.*;
import java.util.*;
import java.util.List;

@Repository
public class SharedPhraseRepositoryImpl implements SharedPhraseRepository {

    private static final String LOCK_APP_USER_BY_ID =
            "select id from app_user where id=? for update";
    private static final String FIND_PHRASE_ENC_OF_SHARED_PHRASE_BY_USER_ID =
            "select phrase_enc from shared_phrase where user_id=?";
    private static final String INSERT_SHARED_PHRASE =
            "insert into shared_phrase(user_id,phrase_enc,created_at) values(?,?,?)";
    private static final String DELETE_SHARED_PHRASE_BY_USER_ID =
            "delete from shared_phrase where user_id=?";
    private static final String DELETE_SHARED_PHRASE_BY_ID =
            "delete from shared_phrase where id=?";
    private static final String DELETE_SHARED_PHRASE_BY_CREATED_AT =
            "delete from shared_phrase where created_at<?";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public SharedPhraseRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public Long lockAppUserById(long uid) {
        return db.queryForObject(LOCK_APP_USER_BY_ID, Long.class, uid);
    }

    @Override
    public List<String> findPhraseEncOfSharedPhraseByUserId(long uid) {
        return db.queryForList(FIND_PHRASE_ENC_OF_SHARED_PHRASE_BY_USER_ID, String.class, uid);
    }

    @Override
    public int insertSharedPhrase(long uid, String phraseEnc, long createdAt) {
        return db.update(INSERT_SHARED_PHRASE, uid, phraseEnc, createdAt);
    }

    @Override
    public int deleteSharedPhraseByUserId(long uid) {
        return db.update(DELETE_SHARED_PHRASE_BY_USER_ID, uid);
    }

    @Override
    public int deleteSharedPhraseById(long id) {
        return db.update(DELETE_SHARED_PHRASE_BY_ID, id);
    }

    @Override
    public int deleteSharedPhraseByCreatedAt(long createdAt) {
        return db.update(DELETE_SHARED_PHRASE_BY_CREATED_AT, createdAt);
    }

    @Override
    public List<SharedPhrase> findLatestPhrases(int limit) {
        return db.query("select id,phrase_enc,created_at from shared_phrase order by id desc limit ?",
                (rs, i) -> new SharedPhrase(rs.getLong(1), crypto.decryptText(rs.getString(2)), Instant.ofEpochSecond(rs.getLong(3)).toString()), limit);
    }
}
