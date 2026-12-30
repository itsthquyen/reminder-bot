package vn.botnhacviec.webpush.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.reminder.service.ReminderEcho;
import vn.botnhacviec.user.repository.ChannelAccountRepository;
import vn.botnhacviec.webpush.constants.WebPushConstants;
import vn.botnhacviec.webpush.constants.WebPushMessages;
import vn.botnhacviec.webpush.dto.PushDevice;
import vn.botnhacviec.webpush.dto.PushKeys;
import vn.botnhacviec.webpush.repository.WebPushRepository;
import vn.botnhacviec.webpush.service.WebPushService;
import vn.botnhacviec.webpush.utils.PushCrypto;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Map;

@Service
public class WebPushServiceImpl implements WebPushService, ReminderEcho {

    private static final Logger log = LoggerFactory.getLogger(WebPushServiceImpl.class);

    private final WebPushRepository repository;
    private final ChannelAccountRepository accounts;
    private final AccountGuardService guard;
    private final AppProperties props;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    /** Không theo chuyển hướng: địa chỉ đã được kiểm, địa chỉ mới thì chưa. */
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(WebPushConstants.TIMEOUT).followRedirects(HttpClient.Redirect.NEVER).build();

    public WebPushServiceImpl(WebPushRepository repository, ChannelAccountRepository accounts, AccountGuardService guard, AppProperties props,
            TimeProvider time, TransactionTemplate tx, ObjectMapper json) {
        this.repository = repository;
        this.accounts = accounts;
        this.guard = guard;
        this.props = props;
        this.time = time;
        this.tx = tx;
        this.json = json;
    }

    @Override
    public String publicKey() {
        return keys().publicKey();
    }

    private PushKeys keys() {
        return repository.findKeys().orElseGet(() -> {
            try {
                PushKeys fresh = PushCrypto.newKeys();
                tx.executeWithoutResult(s -> repository.saveKeys(fresh));
                return fresh;
            } catch (DuplicateKeyException e) {
                return repository.findKeys().orElseThrow(); // tiến trình khác vừa tạo
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Override
    public void subscribe(long userId, PushDevice device) {
        if (device.endpoint() == null || !trusted(device.endpoint()) || !PushCrypto.valid(device)) throw ApiException.badRequest(WebPushMessages.BAD_DEVICE);
        var old = repository.findDevices(userId);
        tx.executeWithoutResult(s -> {
            old.stream().skip(WebPushConstants.MAX_DEVICES - 1L).forEach(d -> repository.delete(userId, d.endpoint()));
            repository.save(userId, device, time.now());
        });
        post(userId, device, WebPushMessages.TITLE, WebPushMessages.TEST);
    }

    public static boolean trusted(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            return "https".equals(uri.getScheme()) && host != null && uri.getUserInfo() == null && uri.getPort() == -1
                    && (WebPushConstants.HOSTS.contains(host) || WebPushConstants.HOST_SUFFIXES.stream().anyMatch(host::endsWith));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public void unsubscribe(long userId, String endpoint) {
        repository.delete(userId, endpoint);
    }

    @Override
    public int send(long userId, String body) {
        return sendAll(userId, WebPushMessages.TITLE, body);
    }

    private int sendAll(long userId, String title, String body) {
        int sent = 0;
        for (var device : repository.findDevices(userId)) if (post(userId, device, title, body)) sent++;
        return sent;
    }

    private boolean locked(long userId) {
        return accounts.findByUserIdOrderByPrimaryDescIdAsc(userId).stream().anyMatch(a -> guard.chatLocked(a.getId()));
    }

    @Override
    public int notify(long userId, String title, String body) {
        return sendAll(userId, title, locked(userId) ? WebPushMessages.LOCKED : body);
    }

    /** Chat đang khóa bằng PIN thì thông báo cũng không lộ nội dung. */
    @Override
    public boolean echo(long userId, String text) {
        return send(userId, locked(userId) ? WebPushMessages.LOCKED : text) > 0;
    }

    private boolean post(long userId, PushDevice device, String title, String body) {
        try {
            String shown = body.length() > WebPushConstants.MAX_BODY ? body.substring(0, WebPushConstants.MAX_BODY) + "…" : body;
            byte[] payload = json.writeValueAsString(Map.of("title", title, "body", shown)).getBytes(StandardCharsets.UTF_8);
            URI uri = URI.create(device.endpoint());
            PushKeys keys = keys();
            String token = PushCrypto.token("https://" + uri.getHost(), props.baseUrl(), time.now().plus(WebPushConstants.TOKEN_LIFE).getEpochSecond(), keys);
            var request = HttpRequest.newBuilder(uri).timeout(WebPushConstants.TIMEOUT)
                    .header("Authorization", "vapid t=" + token + ", k=" + keys.publicKey())
                    .header("Content-Encoding", "aes128gcm").header("Content-Type", "application/octet-stream")
                    .header("TTL", String.valueOf(WebPushConstants.TTL_SECONDS)).header("Urgency", "high")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(PushCrypto.encrypt(payload, device))).build();
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            // Trình duyệt đã gỡ quyền hoặc xóa đăng ký
            if (status == HttpCodes.NOT_FOUND || status == WebPushConstants.GONE) repository.delete(userId, device.endpoint());
            else if (status >= HttpCodes.BAD_REQUEST) log.warn("Dịch vụ đẩy {} trả về {}", uri.getHost(), status);
            return status < HttpCodes.BAD_REQUEST;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            log.warn("Không gửi được thông báo đẩy: {}", e.getClass().getSimpleName());
            return false;
        }
    }
}
