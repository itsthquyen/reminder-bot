package vn.botnhacviec.account.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.account.constants.AccountLimits;
import vn.botnhacviec.account.domain.WebLogin;
import vn.botnhacviec.account.domain.WebSession;
import vn.botnhacviec.account.repository.WebLoginRepository;
import vn.botnhacviec.account.repository.WebSessionRepository;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.account.utils.TelegramInitData;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.SessionTokens;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.user.service.UserService;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class WebAuthServiceImpl implements WebAuthService {

    public static final Duration LOGIN_TTL = Duration.ofMinutes(10);
    public static final Duration INIT_DATA_MAX_AGE = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final WebLoginRepository logins;
    private final WebSessionRepository sessions;
    private final UserService users;
    private final TimeProvider time;
    private final AppProperties props;
    private final TelegramProperties telegram;
    private final ObjectMapper json;
    private final AccountGuardService guard;

    public WebAuthServiceImpl(WebLoginRepository logins, WebSessionRepository sessions, UserService users,
                          TimeProvider time, AppProperties props, TelegramProperties telegram, ObjectMapper json, AccountGuardService guard) {
        this.guard = guard;
        this.logins = logins;
        this.sessions = sessions;
        this.users = users;
        this.time = time;
        this.props = props;
        this.telegram = telegram;
        this.json = json;
    }

    @Override
    @Transactional
    public String createLoginLink(Long userId) {
        guard.lockRow(userId);
        Instant now = time.now();
        logins.deleteExpired(now);
        logins.revoke(userId);
        String token = randomToken();
        logins.save(new WebLogin(SessionTokens.sha256(token), userId, now.plus(LOGIN_TTL)));
        return dashboardUrl() + "#/login?t=" + token;
    }

    @Override
    public String dashboardUrl() {
        return props.baseUrl().replaceAll("/+$", "") + "/app/";
    }

    @Override
    @Transactional
    public Optional<String> exchange(String loginToken) {
        if (loginToken == null || loginToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = time.now();
        String h = SessionTokens.sha256(loginToken.strip());
        Optional<WebLogin> l = logins.lockToken(h);
        l.ifPresent(x -> logins.deleteById(h));
        return l.filter(x -> x.getExpiresAt().isAfter(now) && !guard.suspended(x.getUserId())).map(x -> newSession(x.getUserId(), now));
    }

    @Override
    @Transactional
    public Optional<String> telegram(String initData) {
        Instant now = time.now();
        return TelegramInitData.validate(initData, telegram.token(), now, INIT_DATA_MAX_AGE, json)
                .map(u -> users.resolveMentioned(Channel.TELEGRAM, String.valueOf(u.id()), u.displayName()))
                .filter(ctx -> !guard.suspended(ctx.user().getId()))
                .map(ctx -> newSession(ctx.user().getId(), now));
    }

    @Override
    @Transactional
    public Optional<Long> authenticate(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = time.now();
        return sessions.findById(SessionTokens.sha256(sessionToken.strip()))
                .filter(s -> s.getExpiresAt().isAfter(now))
                .map(s -> {
                    if (s.getLastSeenAt().plus(Duration.ofMinutes(AccountLimits.SESSION_TOUCH_MINUTES)).isBefore(now)) {
                        s.seen(now);
                    }
                    return s.getUserId();
                });
    }

    @Override
    @Transactional
    public void logout(String sessionToken) {
        if (sessionToken != null) {
            sessions.deleteById(SessionTokens.sha256(sessionToken.strip()));
        }
    }

    private String newSession(Long userId, Instant now) {
        return newSession(userId,now,false);
    }

    @Override
    public String newSession(Long userId, Instant now, boolean remember) {
        sessions.deleteExpired(now);
        String token = randomToken();
        sessions.save(new WebSession(SessionTokens.sha256(token), userId, now, now.plus(SessionTokens.SESSION_TTL),remember));
        return token;
    }

    private static String randomToken() {
        byte[] b = new byte[AccountLimits.TOKEN_BYTES];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebSession> sessions(long userId) {
        return sessions.findByUserIdAndExpiresAtAfterOrderByLastSeenAtDesc(userId, time.now());
    }

    @Override
    @Transactional
    public void logoutAll(long userId) {
        sessions.deleteForUser(userId);
        logins.revoke(userId);
    }
}
