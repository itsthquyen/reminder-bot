package vn.botnhacviec.channel.zalo.rest;

import org.springframework.context.annotation.Conditional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import vn.botnhacviec.channel.zalo.ZaloApiClient;
import vn.botnhacviec.channel.zalo.ZaloApiException;
import vn.botnhacviec.channel.zalo.ZaloConfig;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kết nối Zalo OA một lần (OAuth v4 + PKCE):
 * chủ bot mở {@code /zalo/oauth/start?key=<APP_ADMIN_KEY>} → đăng nhập Zalo, chọn OA, đồng ý →
 * Zalo chuyển về {@code /zalo/oauth/callback} → server đổi mã lấy token và lưu DB.
 */
@RestController
@Conditional(ZaloConfig.OnZaloActive.class)
public class ZaloOAuthController {

    public static final String CALLBACK = "/zalo/oauth/callback";
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppProperties props;
    private final ZaloApiClient api;
    private final ZaloTokenService tokens;
    private final TimeProvider time;
    /** state → (code_verifier, hạn). Chỉ sống vài phút nên giữ trong bộ nhớ là đủ. */
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();

    private record Pending(String verifier, Instant expires) {
    }

    public ZaloOAuthController(AppProperties props, ZaloApiClient api, ZaloTokenService tokens, TimeProvider time) {
        this.props = props;
        this.api = api;
        this.tokens = tokens;
        this.time = time;
    }

    @GetMapping("/zalo/oauth/start")
    public ResponseEntity<String> start(@RequestParam(value = "key", required = false) String key) {
        String admin = props.adminKey();
        if (admin == null || admin.length() < 16 || key == null
                || !MessageDigest.isEqual(admin.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(403).contentType(MediaType.TEXT_PLAIN)
                    .body("Sai khóa quản trị (APP_ADMIN_KEY phải dài tối thiểu 16 ký tự).");
        }
        Instant now = time.now();
        pending.values().removeIf(p -> p.expires().isBefore(now));
        String verifier = randomUrlSafe(32);
        String state = randomUrlSafe(16);
        pending.put(state, new Pending(verifier, now.plus(STATE_TTL)));
        URI uri = UriComponentsBuilder.fromUriString(props.zalo().oauthUrl() + "/v4/oa/permission")
                .queryParam("app_id", props.zalo().appId())
                .queryParam("redirect_uri", props.baseUrl().replaceAll("/+$", "") + CALLBACK)
                .queryParam("code_challenge", challenge(verifier))
                .queryParam("state", state)
                .encode().build().toUri();
        return ResponseEntity.status(302).header(HttpHeaders.LOCATION, uri.toString()).build();
    }

    @GetMapping(CALLBACK)
    public ResponseEntity<String> callback(@RequestParam(value = "code", required = false) String code,
                                           @RequestParam(value = "state", required = false) String state) {
        Pending p = state == null ? null : pending.remove(state);
        if (code == null || p == null || p.expires().isBefore(time.now())) {
            return text(400, "Yêu cầu không hợp lệ hoặc đã hết hạn. Mở lại /zalo/oauth/start.");
        }
        try {
            tokens.store(api.exchangeCode(code, p.verifier()));
            return text(200, "✅ Đã kết nối Zalo OA. Bạn có thể đóng trang này.");
        } catch (ZaloApiException e) {
            return text(502, "❌ Không lấy được token từ Zalo: " + e.getMessage());
        }
    }

    /** code_challenge = BASE64URL(SHA256(code_verifier)), không có dấu "=". */
    public static String challenge(String verifier) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String randomUrlSafe(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static ResponseEntity<String> text(int status, String body) {
        return ResponseEntity.status(status).contentType(new MediaType("text", "plain", StandardCharsets.UTF_8)).body(body);
    }
}
