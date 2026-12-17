package vn.botnhacviec.channel.zalo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.common.TimeProvider;

import java.time.Duration;
import java.time.Instant;

/**
 * Quản lý access token của Zalo OA: lưu DB, tự làm mới trước khi hết hạn.
 * Refresh token chỉ dùng được MỘT lần → token mới được lưu ngay trong cùng transaction (có khóa dòng).
 */
public class ZaloTokenService {

    public static final String NAME = "ZALO_OA";
    /** Làm mới khi token còn dưới khoảng này. */
    static final Duration REFRESH_MARGIN = Duration.ofHours(1);

    private static final Logger log = LoggerFactory.getLogger(ZaloTokenService.class);

    private final PlatformTokenRepository repo;
    private final ZaloApiClient api;
    private final TimeProvider time;
    private final TransactionTemplate tx;

    public ZaloTokenService(PlatformTokenRepository repo, ZaloApiClient api, TimeProvider time, TransactionTemplate tx) {
        this.repo = repo;
        this.api = api;
        this.time = time;
        this.tx = tx;
    }

    /** Access token đang dùng được; sắp hết hạn thì làm mới trước. */
    public String accessToken() {
        PlatformToken t = tx.execute(s -> repo.findById(NAME).orElse(null));
        if (t == null) {
            throw new ChannelException(ChannelException.Kind.PERMANENT,
                    "Chưa kết nối Zalo OA. Mở /zalo/oauth/start?key=<APP_ADMIN_KEY> để kết nối.");
        }
        if (t.getExpiresAt().isBefore(time.now().plus(Duration.ofMinutes(5)))) {
            refreshIfNeeded();
            t = tx.execute(s -> repo.findById(NAME).orElseThrow());
        }
        return t.getAccessToken();
    }

    /** Lưu token lấy được từ OAuth. */
    public void store(ZaloApiClient.TokenResponse r) {
        Instant now = time.now();
        tx.executeWithoutResult(s -> {
            PlatformToken t = repo.findById(NAME).orElseGet(() -> new PlatformToken(NAME));
            t.update(r.accessToken(), r.refreshToken(), now.plusSeconds(r.expiresInSeconds()), now);
            repo.save(t);
        });
        log.info("✅ Zalo OA: đã lưu token, hết hạn sau {} giây", r.expiresInSeconds());
    }

    /** Làm mới nếu sắp hết hạn. Chạy định kỳ mỗi 30 phút. @return true nếu đã làm mới */
    public boolean refreshIfNeeded() {
        Boolean done = tx.execute(s -> {
            PlatformToken t = repo.lockByName(NAME).orElse(null);
            Instant now = time.now();
            if (t == null || t.getRefreshToken() == null || t.getExpiresAt().isAfter(now.plus(REFRESH_MARGIN))) {
                return false;
            }
            ZaloApiClient.TokenResponse r = api.refresh(t.getRefreshToken());
            t.update(r.accessToken(), r.refreshToken(), now.plusSeconds(r.expiresInSeconds()), now);
            return true;
        });
        if (Boolean.TRUE.equals(done)) {
            log.info("Zalo OA: đã làm mới access token");
        }
        return Boolean.TRUE.equals(done);
    }

    public void refreshSafely() {
        try {
            refreshIfNeeded();
        } catch (RuntimeException e) {
            log.error("❌ Zalo OA: làm mới token thất bại ({}). Nếu kéo dài, kết nối lại qua /zalo/oauth/start", e.getMessage());
        }
    }
}
