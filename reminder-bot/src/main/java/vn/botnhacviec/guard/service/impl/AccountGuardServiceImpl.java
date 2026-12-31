package vn.botnhacviec.guard.service.impl;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.common.utils.SessionTokens;
import vn.botnhacviec.guard.constants.AccountGuardConstants;
import vn.botnhacviec.guard.constants.AccountGuardMessages;
import vn.botnhacviec.guard.constants.AccountGuardPatterns;
import vn.botnhacviec.guard.constants.GuardLimits;
import vn.botnhacviec.guard.repository.AccountGuardRepository;
import vn.botnhacviec.guard.service.AccountGuardService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Base64;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AccountGuardServiceImpl implements AccountGuardService {
    private final AccountGuardRepository repository;
    private final TimeProvider clock;
    private final CryptoService crypto;
    private final Set<String> admins;
    private final int limit;
    private final long quota;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Map<String,Deque<Long>> buckets = new LinkedHashMap<>(256, .75f, true);

    public AccountGuardServiceImpl(DataSource source, AccountGuardRepository repository, TimeProvider clock, CryptoService crypto,
                        @Value("${APP_ADMIN_TELEGRAM_IDS:}") String ids,
                        @Value("${APP_MESSAGES_PER_MINUTE:30}") int limit,
                        @Value("${APP_PHOTO_QUOTA_BYTES:52428800}") long quota) {
        this.repository = repository;
        this.clock = clock;
        this.crypto = crypto;
        admins = new HashSet<>(Arrays.asList(AccountGuardPatterns.COMMA.split(ids.strip())));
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
        if (buckets.size() > GuardLimits.MAX_RATE_BUCKETS) buckets.remove(buckets.keySet().iterator().next());
        while (!q.isEmpty() && q.peekFirst() <= now - GuardLimits.RATE_WINDOW_SECONDS) q.removeFirst();
        if (q.size() > max) return GuardLimits.GATE_TOO_FAST;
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
        var rows = repository.findChannelAccountByChannelAndExternalUserId(msg.channel().name(), msg.externalUserId());
        if (rows.isEmpty()) return 0;
        var row = rows.getFirst();
        if (Boolean.TRUE.equals(row.get("suspended"))) return GuardLimits.GATE_BLOCKED;
        result = take("user/" + row.get("user_id"), limit);
        if (result != 0) return result;
        if (msg.privateChat() && Boolean.TRUE.equals(row.get("secured"))
                && locked(msg.channel().name(), ((Number)row.get("unlocked_until")).longValue())) return GuardLimits.GATE_CHAT_LOCKED;
        return 0;
    }

    @Override
    public boolean suspended(long id) {
        return repository.countAppUserByIdAndSuspended(id) == 0;
    }
    @Override
    public boolean admin(long id) {
        if (admins.isEmpty()) return false;
        var accounts = repository.findChannelAccountByUserId(id);
        return accounts.size()==1 && "TELEGRAM".equals(accounts.getFirst().get("channel"))
                && admins.contains(accounts.getFirst().get("external_user_id"));
    }
    @Override
    public List<Long> admins() {
        return admins.stream().flatMap(external -> repository.findUserIds("TELEGRAM", external).stream()).filter(this::admin).distinct().toList();
    }
    @Override
    public void requireAdmin(long userId) {
        if (!admin(userId) || !protectedByPin(userId)) throw ApiException.forbidden(AccountGuardMessages.CAN_QUYEN_QUAN_TRI_VA);
    }
    @Override
    public boolean hasPassword(long id) {
        return repository.countWebPasswordByUserId(id)>0;
    }

    @Override
    public boolean protectedByPin(long id) {
        return repository.countAppUserByIdAndPinHash(id)>0;
    }
    @Override
    public boolean unlocked(long id, String hash) {
        return repository.countWebSessionByUserIdAndTokenHashAndPinHash(id, hash, now())>0;
    }
    @Override
    public boolean chatLocked(long id) {
        return repository.findChannelLock(id).stream().findFirst()
                .map(lock -> lock.secured() && locked(lock.channel(), lock.unlockedUntil())).orElse(true);
    }
    @Override
    public long usage(long uid) {
        return repository.sumNoteByUserId(uid);
    }
    @Override
    public void queueDeletion(String path) {
        repository.insertMediaCleanup(path);
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    public void afterCommit() { removeFile(path); }
                });
    }
    @Override
    public void cleanupIfRollback(String path) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    public void afterCompletion(int status) {
                        if(status==STATUS_ROLLED_BACK) removeFile(path);
                    }
                });
    }
    private void removeFile(String path) {
        try { Files.deleteIfExists(Path.of(path)); }
        catch (IOException ignored) { /* scheduled retry */ }
    }
    @Scheduled(fixedDelay=300000)
    public void cleanup() {
        for(String file:repository.findFilePathOfMediaCleanup()) {
            removeFile(file);
            if(Files.notExists(Path.of(file)))
                repository.deleteMediaCleanupByFilePath(file);
        }
    }
    @EventListener(ApplicationReadyEvent.class)
    public void backfill() {
        for(var row:repository.findNoteByMediaBytesAndMediaPath()) {
            var path=Path.of((String)row.get("media_path"));
            try {
                if(Files.isRegularFile(path))
                    repository.updateNoteMediaBytesById(crypto.decrypt(Files.readAllBytes(path)).length, row.get("id"));
            } catch(IOException e) { throw new IllegalStateException(AccountGuardMessages.KHONG_DOC_DUOC_KHO_ANH,e); }
        }
    }
    @Override
    public void lockRow(long id) {
        repository.lockAppUserById(id);
    }
    @Override
    @Transactional
    public void lock(long uid) {
        resetSessions(uid);
        repository.updateChannelAccountUnlockedUntilByUserIdAndChannel(MANUAL_LOCK, uid);
    }
    private void resetSessions(long uid) {
        repository.deleteConversationFocusByUserId(uid);
        repository.deletePendingChoiceByUserId(uid);
        repository.deletePersonalContextByUserId(uid);
        repository.deleteFinanceProposalByUserId(uid);
        repository.deleteFinanceSessionByUserId(uid);
        repository.updateFinanceReceiptNextAttemptByUserId(uid);
        repository.updateWebSessionUnlockedUntilRememberDeviceByUserId(uid);
        repository.updateChannelAccountUnlockedUntilByUserIdAndChannel2(uid);
    }
    private static byte[] derive(String pin, byte[] salt) {
        var spec = new PBEKeySpec(pin.toCharArray(), salt, GuardLimits.PIN_ROUNDS, GuardLimits.HASH_BITS);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    private static boolean valid(String pin) { return pin != null && AccountGuardPatterns.VALID_PATTERN_6_12.matcher(pin).matches(); }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(long uid, String pin, boolean required) {
        lockRow(uid);
        var row = repository.findAppUserById(uid);
        String cipher = (String)row.get("pin_hash");
        if (cipher == null) {
            if (required) throw ApiException.forbidden(AccountGuardMessages.HAY_DAT_PIN_TRUOC);
            return;
        }
        if (((Number)row.get("pin_retry_at")).longValue()>now()) throw new ApiException(HttpCodes.TOO_MANY_REQUESTS,AccountGuardMessages.PIN_TAM_KHOA_THU_LAI);
        String[] hash = crypto.decryptText(cipher).split(":");
        if (!valid(pin) || !MessageDigest.isEqual(Base64.getDecoder().decode(hash[1]),derive(pin,Base64.getDecoder().decode(hash[0])))) {
            int n = ((Number)row.get("pin_failures")).intValue()+1;
            repository.updateAppUserPinFailuresPinRetryAtById(n>=GuardLimits.MAX_PIN_FAILURES?0:n,
                    n>=GuardLimits.MAX_PIN_FAILURES?now()+AccountGuardConstants.UNLOCK_SECONDS:0, uid);
            throw new ApiException(n>=GuardLimits.MAX_PIN_FAILURES?HttpCodes.TOO_MANY_REQUESTS:HttpCodes.FORBIDDEN,
                    n>=GuardLimits.MAX_PIN_FAILURES?AccountGuardMessages.PIN_TAM_KHOA_15_PHUT:AccountGuardMessages.PIN_KHONG_DUNG);
        }
        repository.updateAppUserPinFailuresPinRetryAtById2(uid);
    }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void setPin(long uid,String current,String next,String session) {
        if (!valid(next)) throw ApiException.badRequest(AccountGuardMessages.PIN_CAN_6_12_CHU);
        verify(uid,current,false);
        byte[] salt = new byte[GuardLimits.SALT_BYTES];
        RANDOM.nextBytes(salt);
        var enc = Base64.getEncoder();
        var hash = enc.encodeToString(salt)+":"+enc.encodeToString(derive(next,salt));
        repository.updateAppUserPinHashById(crypto.encryptText(hash), uid);
        repository.deleteWebSessionByUserIdAndTokenHash(uid, session);
        repository.deleteWebLoginByUserId(uid);
        repository.deleteLinkCodeByUserId(uid);
        resetSessions(uid);
        unlock(uid,session);
    }

    @Override
    public void unlock(long uid,String hash) {
        repository.updateWebSessionUnlockedUntilByUserIdAndTokenHash(now()+SessionTokens.SESSION_TTL.toSeconds(),
                now()+AccountGuardConstants.UNLOCK_SECONDS, uid, hash);
    }
    @Override
    public void unlockChat(long uid,String channel) {
        long until = "TELEGRAM".equals(channel) ? 0 : now()+AccountGuardConstants.UNLOCK_SECONDS;
        int n = repository.updateChannelAccountUnlockedUntilByUserIdAndChannelAndDmOpen(until, uid, channel);
        if(n==0) throw ApiException.badRequest(AccountGuardMessages.HAY_MO_CHAT_RIENG_VOI);
    }

    @Override
    @Transactional
    public void suspend(long actor,long id, boolean value) {
        if (!admin(actor) || suspended(actor) || actor==id || admin(id)) throw ApiException.forbidden(AccountGuardMessages.KHONG_DUOC_DOI_TRANG_THAI);
        if(repository.updateAppUserSuspendedById(value, id)!=1) throw ApiException.notFound(AccountGuardMessages.KHONG_TIM_THAY_NGUOI_DUNG);
        if(value) {
            resetSessions(id);
            for(String table: List.of("web_session","web_login","link_code"))
                repository.deleteWhereByUserId(table, id);
            repository.deletePendingChoiceByUserId2(id);
            repository.deleteShareLinkByCreatedBy(id);
        }
    }
}
