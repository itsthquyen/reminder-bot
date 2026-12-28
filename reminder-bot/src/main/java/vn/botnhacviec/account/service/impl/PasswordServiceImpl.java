package vn.botnhacviec.account.service.impl;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.account.constants.AccountLimits;
import vn.botnhacviec.account.constants.PasswordMessages;
import vn.botnhacviec.account.constants.PasswordPatterns;
import vn.botnhacviec.account.dto.CredentialsDto;
import vn.botnhacviec.account.repository.PasswordRepository;
import vn.botnhacviec.account.service.PasswordService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.guard.constants.GuardLimits;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.service.UserService;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;

@Service
public class PasswordServiceImpl implements PasswordService {
    private final PasswordRepository repository;
    private final AccountGuardService guard;
    private final AppUserRepository users;
    private final UserService profiles;
    private final TimeProvider clock;
    private final AppProperties props;
    private final WebAuthService auth;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ROUNDS = 600000;

    public PasswordServiceImpl(PasswordRepository repository, AccountGuardService guard, AppUserRepository users, UserService profiles,
                    TimeProvider clock, AppProperties props, WebAuthService auth) {
        this.repository = repository;
        this.guard = guard;
        this.users = users;
        this.profiles = profiles;
        this.clock = clock;
        this.props = props;
        this.auth = auth;
    }

    private static byte[] derive(String password, byte[] salt, int rounds) {
        var spec = new PBEKeySpec(password.toCharArray(), salt, rounds, GuardLimits.HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally { spec.clearPassword(); }
    }

    private static String hash(String password) {
        byte[] salt = new byte[GuardLimits.SALT_BYTES];
        RANDOM.nextBytes(salt);
        var b64 = Base64.getEncoder();
        return ROUNDS + ":" + b64.encodeToString(salt) + ":" + b64.encodeToString(derive(password, salt, ROUNDS));
    }

    private static boolean matches(String password, String stored) {
        if (password == null || password.length() > AccountLimits.MAX_PASSWORD) return false;
        if (stored == null) {
            derive(password, new byte[GuardLimits.SALT_BYTES], ROUNDS);
            return false;
        }
        String[] parts = stored.split(":");
        var b64 = Base64.getDecoder();
        return MessageDigest.isEqual(b64.decode(parts[2]),
                derive(password, b64.decode(parts[1]), Integer.parseInt(parts[0])));
    }

    private static String name(CredentialsDto c) {
        String name = Objects.toString(c.username(), "").strip().toLowerCase(Locale.ROOT);
        if (!PasswordPatterns.NAME_PATTERN_2_39.matcher(name).matches())
            throw ApiException.badRequest(PasswordMessages.TEN_DANG_NHAP_CAN_3);
        return name;
    }

    private void store(long uid, String name, String password, boolean existing) {
        if (password == null || password.length() < AccountLimits.MIN_PASSWORD || password.length() > AccountLimits.MAX_PASSWORD || password.isBlank()
                || password.strip().equalsIgnoreCase(name))
            throw ApiException.badRequest(PasswordMessages.DUNG_MAT_KHAU_12_KY);
        try {
            if (existing) repository.updateWebPasswordLoginNamePasswordHashByUserId(name, hash(password), uid);
            else repository.insertWebPassword(name, hash(password), uid);
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpCodes.CONFLICT,PasswordMessages.TEN_DANG_NHAP_DA_DUOC);
        }
    }

    private void limit(String key, int max) {
        if (guard.take(key,max)!=0) throw new ApiException(HttpCodes.TOO_MANY_REQUESTS,PasswordMessages.BAN_THU_QUA_NHIEU_LAN);
    }

    @Override
    @Transactional
    public String register(CredentialsDto c, String ip) {
        limit("register/"+ip,AccountLimits.REGISTRATIONS_PER_MINUTE);
        var name = name(c);
        var user = users.saveAndFlush(new AppUser(name, props.defaultTimezone(), null, clock.now()));
        store(user.getId(),name,c.password(),false);
        profiles.contextOf(user.getId());
        return auth.newSession(user.getId(),clock.now(),c.trusted());
    }

    @Override
    @Transactional
    public String login(CredentialsDto c, String ip) {
        limit("signin/"+ip,AccountLimits.LOGINS_PER_IP);
        var name = name(c);
        limit("password/"+name,AccountLimits.LOGINS_PER_ACCOUNT);
        var rows = repository.findWebPasswordByLoginName(name);
        String stored = rows.isEmpty() ? null : (String) rows.getFirst().get("password_hash");
        if (!matches(c.password(),stored)) throw new ApiException(HttpCodes.UNAUTHORIZED,PasswordMessages.TEN_DANG_NHAP_HOAC_MAT);
        long uid = ((Number)rows.getFirst().get("user_id")).longValue();
        guard.lockRow(uid);
        if (guard.suspended(uid) || repository.countWebPasswordByUserIdAndPasswordHash(uid,
                stored)==0) throw ApiException.forbidden(PasswordMessages.TAI_KHOAN_KHONG_KHA_DUNG);
        return auth.newSession(uid,clock.now(),c.trusted());
    }

    @Override
    public String username(long uid) {
        return repository.findLoginNameOfWebPasswordByUserId(uid)
                .stream().findFirst().orElse("");
    }

    @Override
    @Transactional(noRollbackFor=PinFailure.class)
    public void configure(long uid, String session, CredentialsDto c) {
        limit("configure/"+uid,AccountLimits.LOGINS_PER_ACCOUNT);
        guard.lockRow(uid);
        var passwords = repository.findPasswordHashOfWebPasswordByUserId(uid);
        if (!passwords.isEmpty() && !matches(c.currentPassword(),passwords.getFirst()))
            throw ApiException.forbidden(PasswordMessages.MAT_KHAU_HIEN_TAI_KHONG);
        if (guard.protectedByPin(uid)) {
            try { guard.verify(uid,c.pin(),true); }
            catch (ApiException e) { throw new PinFailure(e); }
        }
        store(uid,name(c),c.password(),!passwords.isEmpty());
        repository.deleteWebSessionByUserIdAndTokenHash(uid, session);
        repository.deleteWebLoginByUserId(uid);
        repository.updateWebSessionRememberDeviceByUserIdAndTokenHash(c.trusted(), uid, session);
        guard.unlock(uid,session);
    }

    private static final class PinFailure extends ApiException {
        PinFailure(ApiException e) { super(e.status(),e.getMessage()); }
    }
}
