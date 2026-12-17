package vn.botnhacviec.web;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.user.UserService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Đăng nhập dashboard không cần mật khẩu:
 * <ol>
 *   <li>Nhắn /dangnhap cho bot → bot gửi link dùng 1 lần (sống 10 phút).</li>
 *   <li>Mở link → trình duyệt đổi link lấy phiên đăng nhập (30 ngày).</li>
 * </ol>
 * Hoặc mở dashboard dưới dạng Telegram Mini App → đăng nhập tự động bằng initData.
 * Chỉ lưu MÃ BĂM của token trong DB.
 */
@Service
public class WebAuthService {

    static final Duration LOGIN_TTL = Duration.ofMinutes(10);
    static final Duration SESSION_TTL = Duration.ofDays(30);
    static final Duration INIT_DATA_MAX_AGE = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final WebLoginRepository logins;
    private final WebSessionRepository sessions;
    private final UserService users;
    private final TimeProvider time;
    private final AppProperties props;
    private final ObjectMapper json;
    private final AccountGuard guard;

    public WebAuthService(WebLoginRepository logins, WebSessionRepository sessions, UserService users,
                          TimeProvider time, AppProperties props, ObjectMapper json, AccountGuard guard) {
        this.guard = guard;
        this.logins = logins;
        this.sessions = sessions;
        this.users = users;
        this.time = time;
        this.props = props;
        this.json = json;
    }

    /** Tạo link đăng nhập dùng một lần. Token nằm sau dấu # nên không bị ghi vào log của server. */
    @Transactional
    public String createLoginLink(Long userId) {
        guard.lockRow(userId);
        Instant now = time.now();
        logins.deleteExpired(now);
        logins.revoke(userId);
        String token = randomToken();
        logins.save(new WebLogin(sha256(token), userId, now.plus(LOGIN_TTL)));
        return dashboardUrl() + "#/login?t=" + token;
    }

    public String dashboardUrl() {
        return props.baseUrl().replaceAll("/+$", "") + "/app/";
    }

    /** Đổi link đăng nhập lấy phiên. Link chỉ dùng được một lần. */
    @Transactional
    public Optional<String> exchange(String loginToken) {
        if (loginToken == null || loginToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = time.now();
        String h = sha256(loginToken.strip());
        Optional<WebLogin> l = logins.lockToken(h);
        l.ifPresent(x -> logins.deleteById(h));
        return l.filter(x -> x.getExpiresAt().isAfter(now) && !guard.suspended(x.getUserId())).map(x -> newSession(x.getUserId(), now));
    }

    /** Đăng nhập từ Telegram Mini App. */
    @Transactional
    public Optional<String> telegram(String initData) {
        Instant now = time.now();
        return TelegramInitData.validate(initData, props.telegram().token(), now, INIT_DATA_MAX_AGE, json)
                .map(u -> users.resolveMentioned(Channel.TELEGRAM, String.valueOf(u.id()), u.displayName()))
                .filter(ctx -> !guard.suspended(ctx.user().getId()))
                .map(ctx -> newSession(ctx.user().getId(), now));
    }

    /** Tìm người dùng theo token phiên (header Authorization: Bearer …). */
    @Transactional
    public Optional<Long> authenticate(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = time.now();
        return sessions.findById(sha256(sessionToken.strip()))
                .filter(s -> s.getExpiresAt().isAfter(now))
                .map(s -> {
                    if (s.getLastSeenAt().plus(Duration.ofMinutes(5)).isBefore(now)) {
                        s.seen(now);
                    }
                    return s.getUserId();
                });
    }

    @Transactional
    public void logout(String sessionToken) {
        if (sessionToken != null) {
            sessions.deleteById(sha256(sessionToken.strip()));
        }
    }

    private String newSession(Long userId, Instant now) {
        return newSession(userId,now,false);
    }

    String newSession(Long userId, Instant now, boolean remember) {
        sessions.deleteExpired(now);
        String token = randomToken();
        sessions.save(new WebSession(sha256(token), userId, now, now.plus(SESSION_TTL),remember));
        return token;
    }

    private static String randomToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
