package vn.botnhacviec.account.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.account.constants.AccountGuardMessages;
import vn.botnhacviec.account.constants.AccountGuardPatterns;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;

import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.sql.DataSource;

@Service
public class AccountGuardServiceImpl implements AccountGuardService {
    private final JdbcTemplate db;
    private final TimeProvider clock;
    private final CryptoService crypto;
    private final Set<String> admins;
    private final int limit;
    private final long quota;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Map<String,Deque<Long>> buckets = new LinkedHashMap<>(256, .75f, true);

    public AccountGuardServiceImpl(DataSource source, TimeProvider clock, CryptoService crypto,
                        @Value("${APP_ADMIN_TELEGRAM_IDS:}") String ids,
                        @Value("${APP_MESSAGES_PER_MINUTE:30}") int limit,
                        @Value("${APP_PHOTO_QUOTA_BYTES:52428800}") long quota) {
        db = new JdbcTemplate(source);
        this.clock = clock;
        this.crypto = crypto;
        admins = new HashSet<>(Arrays.asList(AccountGuardPatterns.SETUP_PATTERN.split(ids.strip())));
        admins.remove("");
        if (limit < 1 || quota < 1) throw new IllegalArgumentException(AccountGuardMessages.KIEM_TRA_GIOI_HAN_TIN);
        this.limit = limit;
        this.quota = quota;
    }

    @Override
    public long now() { return clock.now().getEpochSecond(); }
    @Override
    public long quota() { return quota; }
    @Override
    public int messageLimit() { return limit; }

    @Override
    public synchronized int take(String key, int max) {
        long now = now();
        var q = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        if (buckets.size() > 50000) buckets.remove(buckets.keySet().iterator().next());
        while (!q.isEmpty() && q.peekFirst() <= now - 60) q.removeFirst();
        if (q.size() > max) return 2;
        q.addLast(now);
        return q.size() > max ? 1 : 0;
    }

    // Telegram không hết hạn theo giờ. Giá trị âm chỉ được đặt khi khóa thủ công.
    private static final long MANUAL_LOCK = -1;
    private boolean locked(String channel, long until) {
        return "TELEGRAM".equals(channel) ? until == MANUAL_LOCK : until <= now();
    }

    @Override
    public int inbound(IncomingMessage msg) {
        if (msg.externalUserId() == null) return 0;
        String key = msg.channel().name() + "/" + msg.externalUserId();
        int result = take(key, limit);
        if (result != 0) return result;
        var rows = db.queryForList("select a.user_id,u.suspended,u.pin_hash is not null as secured,a.unlocked_until " +
                "from channel_account a join app_user u on a.user_id=u.id where a.channel=? and a.external_user_id=?",
                msg.channel().name(), msg.externalUserId());
        if (rows.isEmpty()) return 0;
        var row = rows.getFirst();
        if (Boolean.TRUE.equals(row.get("suspended"))) return 3;
        result = take("user/" + row.get("user_id"), limit);
        if (result != 0) return result;
        if (msg.privateChat() && Boolean.TRUE.equals(row.get("secured"))
                && locked(msg.channel().name(), ((Number)row.get("unlocked_until")).longValue())) return 4;
        return 0;
    }

    @Override
    public boolean suspended(long id) {
        return db.queryForObject("select count(*) from app_user where id=? and suspended=false", Long.class,id) == 0;
    }
    @Override
    public boolean admin(long id) {
        if (admins.isEmpty()) return false;
        var accounts = db.queryForList("select channel,external_user_id from channel_account where user_id=?",id);
        return accounts.size()==1 && "TELEGRAM".equals(accounts.getFirst().get("channel"))
                && admins.contains(accounts.getFirst().get("external_user_id"));
    }
    @Override
    public boolean hasPassword(long id) {
        return db.queryForObject("select count(*) from web_password where user_id=?",Long.class,id)>0;
    }

    @Override
    public boolean protectedByPin(long id) {
        return db.queryForObject("select count(*) from app_user where id=? and pin_hash is not null",Long.class,id)>0;
    }
    @Override
    public boolean unlocked(long id, String hash) {
        return db.queryForObject("select count(*) from web_session s join app_user u on u.id=s.user_id where s.user_id=? and token_hash=? and (u.pin_hash is null or s.unlocked_until>?)",
                Long.class,id,hash,now())>0;
    }
    @Override
    public boolean chatLocked(long id) {
        return db.query("select a.channel,a.unlocked_until,u.pin_hash is not null as secured from channel_account a " +
                "join app_user u on u.id=a.user_id where a.id=? and u.suspended=false",
                (rs,i) -> rs.getBoolean(3) && locked(rs.getString(1),rs.getLong(2)),id)
                .stream().findFirst().orElse(true);
    }
    @Override
    public long usage(long uid) {
        return db.queryForObject("select (select coalesce(sum(media_bytes),0) from note where user_id=?) + "
                +"(select coalesce(sum(d.file_size),0) from personal_document d join personal_item p on p.id=d.item_id where p.user_id=?)",Long.class,uid,uid);
    }
    @Override
    public void queueDeletion(String path) {
        db.update("insert into media_cleanup(file_path) values (?)",path);
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    public void afterCommit() { removeFile(path); }
                });
    }
    @Override
    public void cleanupIfRollback(String path) {
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    public void afterCompletion(int status) {
                        if(status==STATUS_ROLLED_BACK) removeFile(path);
                    }
                });
    }
    private void removeFile(String path) {
        try { java.nio.file.Files.deleteIfExists(java.nio.file.Path.of(path)); }
        catch (java.io.IOException ignored) { /* scheduled retry */ }
    }
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay=300000)
    public void cleanup() {
        for(String file:db.queryForList("select file_path from media_cleanup",String.class)) {
            removeFile(file);
            if(java.nio.file.Files.notExists(java.nio.file.Path.of(file)))
                db.update("delete from media_cleanup where file_path=?",file);
        }
    }
    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void backfill() {
        for(var row:db.queryForList("select id,media_path from note where media_bytes=0 and media_path is not null")) {
            var path=java.nio.file.Path.of((String)row.get("media_path"));
            try {
                if(java.nio.file.Files.isRegularFile(path))
                    db.update("update note set media_bytes=? where id=?",crypto.decrypt(java.nio.file.Files.readAllBytes(path)).length,row.get("id"));
            } catch(java.io.IOException e) { throw new IllegalStateException(AccountGuardMessages.KHONG_DOC_DUOC_KHO_ANH,e); }
        }
    }
    @Override
    public void lockRow(long id) {
        db.queryForObject("select id from app_user where id=? for update", Long.class,id);
    }
    @Override
    @Transactional
    public void lock(long uid) {
        resetSessions(uid);
        db.update("update channel_account set unlocked_until=? where user_id=? and channel='TELEGRAM'",MANUAL_LOCK,uid);
    }
    private void resetSessions(long uid) {
        db.update("delete from conversation_focus where account_id in (select id from channel_account where user_id=?)",uid);
        db.update("delete from pending_choice where account_id in (select id from channel_account where user_id=?)",uid);
        db.update("delete from personal_context where user_id=?",uid);
        db.update("delete from finance_proposal where user_id=?",uid);
        db.update("delete from finance_session where user_id=?",uid);
        db.update("update finance_receipt set next_attempt=null where user_id=?",uid);
        db.update("update web_session set unlocked_until=0,remember_device=false where user_id=?",uid);
        db.update("update channel_account set unlocked_until=0 where user_id=? and channel<>'TELEGRAM'",uid);
    }
    private static byte[] derive(String pin, byte[] salt) {
        var spec = new PBEKeySpec(pin.toCharArray(), salt, 600000, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    private static boolean valid(String pin) { return pin != null && AccountGuardPatterns.VALID_PATTERN_6_12.matcher(pin).matches(); }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(long uid, String pin, boolean required) {
        lockRow(uid);
        var row = db.queryForMap("select pin_hash,pin_failures,pin_retry_at from app_user where id=?",uid);
        String cipher = (String)row.get("pin_hash");
        if (cipher == null) {
            if (required) throw ApiException.forbidden(AccountGuardMessages.HAY_DAT_PIN_TRUOC);
            return;
        }
        if (((Number)row.get("pin_retry_at")).longValue()>now()) throw new ApiException(429,AccountGuardMessages.PIN_TAM_KHOA_THU_LAI);
        String[] hash = crypto.decryptText(cipher).split(":");
        if (!valid(pin) || !MessageDigest.isEqual(Base64.getDecoder().decode(hash[1]),derive(pin,Base64.getDecoder().decode(hash[0])))) {
            int n = ((Number)row.get("pin_failures")).intValue()+1;
            db.update("update app_user set pin_failures=?,pin_retry_at=? where id=?",n>=5?0:n,n>=5?now()+900:0,uid);
            throw new ApiException(n>=5?429:403, n>=5?AccountGuardMessages.PIN_TAM_KHOA_15_PHUT:AccountGuardMessages.PIN_KHONG_DUNG);
        }
        db.update("update app_user set pin_failures=0,pin_retry_at=0 where id=?",uid);
    }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void setPin(long uid,String current,String next,String session) {
        if (!valid(next)) throw ApiException.badRequest(AccountGuardMessages.PIN_CAN_6_12_CHU);
        verify(uid,current,false);
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        var enc = Base64.getEncoder();
        var hash = enc.encodeToString(salt)+":"+enc.encodeToString(derive(next,salt));
        db.update("update app_user set pin_hash=? where id=?",crypto.encryptText(hash),uid);
        db.update("delete from web_session where user_id=? and token_hash<>?",uid,session);
        db.update("delete from web_login where user_id=?",uid);
        db.update("delete from link_code where user_id=?",uid);
        resetSessions(uid);
        unlock(uid,session);
    }

    @Override
    public void unlock(long uid,String hash) {
        db.update("update web_session set unlocked_until=case when remember_device then ? else ? end where user_id=? and token_hash=?",
                now()+SessionTokens.SESSION_TTL.toSeconds(),now()+900,uid,hash);
    }
    @Override
    public void unlockChat(long uid,String channel) {
        long until = "TELEGRAM".equals(channel) ? 0 : now()+900;
        int n = db.update("update channel_account set unlocked_until=? where user_id=? and channel=? and dm_open=true",until,uid,channel);
        if(n==0) throw ApiException.badRequest(AccountGuardMessages.HAY_MO_CHAT_RIENG_VOI);
    }

    @Override
    @Transactional
    public void suspend(long actor,long id, boolean value) {
        if (!admin(actor) || suspended(actor) || actor==id || admin(id)) throw ApiException.forbidden(AccountGuardMessages.KHONG_DUOC_DOI_TRANG_THAI);
        if(db.update("update app_user set suspended=? where id=?",value,id)!=1) throw ApiException.notFound(AccountGuardMessages.KHONG_TIM_THAY_NGUOI_DUNG);
        if(value) {
            resetSessions(id);
            for(String table: List.of("web_session","web_login","link_code"))
                db.update("delete from "+table+" where user_id=?",id);
            db.update("delete from pending_choice where account_id in (select id from channel_account where user_id=?)",id);
            db.update("delete from share_link where created_by=?",id);
        }
    }
}
