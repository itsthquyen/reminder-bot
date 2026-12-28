package vn.botnhacviec.channel.zalo.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.zalo.ZaloConfig;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.constants.ChannelLimits;
import vn.botnhacviec.channel.zalo.ZaloApiClient;
import vn.botnhacviec.channel.zalo.constants.ZaloConstants;
import vn.botnhacviec.channel.zalo.constants.ZaloTokenMessages;
import vn.botnhacviec.channel.zalo.domain.PlatformToken;
import vn.botnhacviec.channel.zalo.repository.PlatformTokenRepository;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.common.TimeProvider;

import java.time.Duration;
import java.time.Instant;

@Service
@Conditional(ZaloConfig.OnZaloActive.class)
public class ZaloTokenServiceImpl implements ZaloTokenService {

    /** Làm mới khi token còn dưới khoảng này. */
    public static final Duration REFRESH_MARGIN = Duration.ofHours(1);

    private static final Logger log = LoggerFactory.getLogger(ZaloTokenServiceImpl.class);

    private final PlatformTokenRepository repo;
    private final ZaloApiClient api;
    private final TimeProvider time;
    private final TransactionTemplate tx;

    public ZaloTokenServiceImpl(PlatformTokenRepository repo, ZaloApiClient api, TimeProvider time, TransactionTemplate tx) {
        this.repo = repo;
        this.api = api;
        this.time = time;
        this.tx = tx;
    }

    @Override
    public String accessToken() {
        PlatformToken t = tx.execute(s -> repo.findById(ZaloConstants.NAME).orElse(null));
        if (t == null) {
            throw new ChannelException(ChannelException.Kind.PERMANENT,
                    ZaloTokenMessages.CHUA_KET_NOI_ZALO_OA);
        }
        if (t.getExpiresAt().isBefore(time.now().plus(Duration.ofMinutes(ChannelLimits.TOKEN_MARGIN_MINUTES)))) {
            refreshIfNeeded();
            t = tx.execute(s -> repo.findById(ZaloConstants.NAME).orElseThrow());
        }
        return t.getAccessToken();
    }

    @Override
    public void store(ZaloApiClient.TokenResponse r) {
        Instant now = time.now();
        tx.executeWithoutResult(s -> {
            PlatformToken t = repo.findById(ZaloConstants.NAME).orElseGet(() -> new PlatformToken(ZaloConstants.NAME));
            t.update(r.accessToken(), r.refreshToken(), now.plusSeconds(r.expiresInSeconds()), now);
            repo.save(t);
        });
        log.info("✅ Zalo OA: đã lưu token, hết hạn sau {} giây", r.expiresInSeconds());
    }

    @Override
    public boolean refreshIfNeeded() {
        Boolean done = tx.execute(s -> {
            PlatformToken t = repo.lockByName(ZaloConstants.NAME).orElse(null);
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

    @Override
    public void refreshSafely() {
        try {
            refreshIfNeeded();
        } catch (RuntimeException e) {
            log.error("❌ Zalo OA: làm mới token thất bại ({}). Nếu kéo dài, kết nối lại qua /zalo/oauth/start", e.getMessage());
        }
    }
}
