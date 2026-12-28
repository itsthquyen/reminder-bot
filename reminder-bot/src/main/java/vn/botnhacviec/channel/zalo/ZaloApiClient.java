package vn.botnhacviec.channel.zalo;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.botnhacviec.channel.constants.ChannelLimits;
import vn.botnhacviec.channel.zalo.constants.ZaloApiClientMessages;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

/**
 * Gọi Zalo Official Account Open API (v3) và OAuth v4.
 * Tài liệu: https://developers.zalo.me/docs — đối chiếu lại khi Zalo đổi API.
 */
public class ZaloApiClient {

    /** Zalo giới hạn độ dài tin tư vấn; cắt bớt cho an toàn. */
    public static final int MAX_TEXT = 2000;
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient api;
    private final RestClient oauth;
    private final RestClient files;
    private final String appId;
    private final String appSecret;

    public ZaloApiClient(RestClient.Builder builder, String apiUrl, String oauthUrl, String appId, String appSecret) {
        this(withTimeouts(builder), apiUrl, oauthUrl, appId, appSecret, true);
    }

    /** Dùng trong test: giữ nguyên request factory của builder (vd MockRestServiceServer). */
    public ZaloApiClient(RestClient.Builder builder, String apiUrl, String oauthUrl, String appId, String appSecret,
                  boolean ignored) {
        this.api = builder.clone().baseUrl(apiUrl).build();
        this.oauth = builder.clone().baseUrl(oauthUrl).build();
        this.files = builder.clone().build();
        this.appId = appId;
        this.appSecret = appSecret;
    }

    private static RestClient.Builder withTimeouts(RestClient.Builder builder) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(ChannelLimits.CONNECT_SECONDS)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(ChannelLimits.ZALO_READ_SECONDS));
        return builder.clone().requestFactory(factory);
    }

    public static final int MAX_IMAGE = 10_485_760;

    /** Chỉ tải từ máy chủ ảnh của Zalo, để địa chỉ lạ không khiến máy chủ gọi ra ngoài. */
    public static boolean trustedImageUrl(String url) {
        try {
            var uri = URI.create(url);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean scheme = "https".equals(uri.getScheme()) || "http".equals(uri.getScheme());
            return scheme && uri.getUserInfo() == null && (host.equals("zdn.vn") || host.endsWith(".zdn.vn")
                    || host.equals("zalo.me") || host.endsWith(".zalo.me"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Tải ảnh người dùng gửi. Trả về null nếu địa chỉ lạ, lỗi mạng hoặc ảnh lớn hơn 10 MiB. */
    public byte[] downloadImage(String url) {
        if (url == null || !trustedImageUrl(url)) return null;
        try {
            return files.get().uri(URI.create(url)).exchange((req, res) -> {
                if (!res.getStatusCode().is2xxSuccessful()) return null;
                byte[] body = res.getBody().readNBytes(MAX_IMAGE + 1);
                return body.length > MAX_IMAGE ? null : body;
            });
        } catch (RestClientException e) {
            return null;
        }
    }

    public record TokenResponse(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    /** Gửi tin tư vấn dạng chữ tới người dùng (theo id người dùng của OA). */
    public void sendText(String accessToken, String userId, String text) {
        String t = text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT - 1) + "…" : text;
        Map<String, Object> body = Map.of(
                "recipient", Map.of("user_id", userId),
                "message", Map.of("text", t));
        Map<String, Object> r;
        try {
            r = api.post().uri("/v3.0/oa/message/cs")
                    .header("access_token", accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((req, res) -> res.bodyTo(MAP));
        } catch (RestClientException e) {
            throw new ZaloApiException(0, ZaloApiClientMessages.LOI_MANG.formatted(e.getMessage()), true);
        }
        int code = errorCode(r);
        if (code != 0) {
            throw new ZaloApiException(code, String.valueOf(r == null ? ZaloApiClientMessages.PHAN_HOI_RONG : r.get("message")), false);
        }
    }

    /** Đổi mã xác thực (sau khi admin đồng ý cấp quyền) lấy token. */
    public TokenResponse exchangeCode(String code, String codeVerifier) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("app_id", appId);
        form.add("code", code);
        form.add("grant_type", "authorization_code");
        form.add("code_verifier", codeVerifier);
        return token(form);
    }

    public TokenResponse refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("app_id", appId);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        return token(form);
    }

    private TokenResponse token(MultiValueMap<String, String> form) {
        Map<String, Object> r;
        try {
            r = oauth.post().uri("/v4/oa/access_token")
                    .header("secret_key", appSecret)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .exchange((req, res) -> res.bodyTo(MAP));
        } catch (RestClientException e) {
            throw new ZaloApiException(0, ZaloApiClientMessages.LOI_MANG_KHI_LAY_TOKEN.formatted(e.getMessage()), true);
        }
        if (r == null || r.get("access_token") == null) {
            Object desc = r == null ? ZaloApiClientMessages.PHAN_HOI_RONG : r.getOrDefault("error_description", r.get("error_name"));
            throw new ZaloApiException(errorCode(r), ZaloApiClientMessages.KHONG_LAY_DUOC_TOKEN.formatted(desc), false);
        }
        long expires = Long.parseLong(String.valueOf(r.getOrDefault("expires_in", "3600")));
        Object refresh = r.get("refresh_token");
        return new TokenResponse(String.valueOf(r.get("access_token")), refresh == null ? null : String.valueOf(refresh),
                expires);
    }

    private static int errorCode(Map<String, Object> r) {
        if (r == null) {
            return -1;
        }
        Object e = r.get("error");
        if (e == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(e));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
