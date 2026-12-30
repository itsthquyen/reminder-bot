package vn.botnhacviec.webpush.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.common.utils.SessionTokens;
import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.dto.PushKeys;
import vn.botnhacviec.webpush.repository.WebPushRepository;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Repository
public class WebPushRepositoryImpl implements WebPushRepository {

    private static final String FIND_KEYS = "select public_key,private_enc from web_push_key where id=1";
    private static final String INSERT_KEYS = "insert into web_push_key(id,public_key,private_enc) values(1,?,?)";
    private static final String FIND_DEVICES = "select endpoint_enc,p256dh,auth_enc from web_push_device where user_id=? order by id desc";
    private static final String DELETE_ENDPOINT = "delete from web_push_device where endpoint_hash=?";
    private static final String DELETE = "delete from web_push_device where user_id=? and endpoint_hash=?";
    private static final String INSERT = "insert into web_push_device(user_id,endpoint_hash,endpoint_enc,p256dh,auth_enc,created_at) values(?,?,?,?,?,?)";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public WebPushRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public Optional<PushKeys> findKeys() {
        return db.query(FIND_KEYS, (rs, i) -> new PushKeys(rs.getString(1), crypto.decryptText(rs.getString(2)))).stream().findFirst();
    }

    @Override
    public void saveKeys(PushKeys keys) {
        db.update(INSERT_KEYS, keys.publicKey(), crypto.encryptText(keys.privateKey()));
    }

    @Override
    public List<PushDevice> findDevices(long userId) {
        return db.query(FIND_DEVICES, (rs, i) -> new PushDevice(crypto.decryptText(rs.getString(1)), rs.getString(2),
                crypto.decryptText(rs.getString(3))), userId);
    }

    @Override
    public void save(long userId, PushDevice device, Instant now) {
        String hash = SessionTokens.sha256(device.endpoint());
        db.update(DELETE_ENDPOINT, hash);
        db.update(INSERT, userId, hash, crypto.encryptText(device.endpoint()), device.p256dh(),
                crypto.encryptText(device.auth()), now.atOffset(ZoneOffset.UTC));
    }

    @Override
    public void delete(long userId, String endpoint) {
        db.update(DELETE, userId, SessionTokens.sha256(endpoint));
    }
}
