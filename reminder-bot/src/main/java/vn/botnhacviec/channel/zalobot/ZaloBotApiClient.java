package vn.botnhacviec.channel.zalobot;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.botnhacviec.channel.constants.ChannelLimits;
import vn.botnhacviec.channel.zalobot.constants.ZaloBotConstants;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

/** Gọi Zalo Bot Platform. Token nằm trong đường dẫn nên mọi thông báo lỗi đều được che. */
public class ZaloBotApiClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient rest;
    private final String token;

    public ZaloBotApiClient(RestClient.Builder builder, String apiUrl, String token) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(ChannelLimits.CONNECT_SECONDS)).build());
        factory.setReadTimeout(Duration.ofSeconds(ChannelLimits.ZALO_READ_SECONDS));
        this.rest = builder.clone().requestFactory(factory).baseUrl(apiUrl + "/bot" + token).build();
        this.token = token;
    }

    public void sendMessage(String chatId, String text) {
        call("sendMessage", Map.of("chat_id", chatId, "text", text));
    }

    public void setWebhook(String url, String secret) {
        call("setWebhook", Map.of("url", url, "secret_token", secret));
    }

    /** Tên tài khoản của bot; cũng là cách hỏi thử xem token còn dùng được không. */
    public String accountName() {
        return call("getMe", Map.of()).get("result") instanceof Map<?, ?> me ? String.valueOf(me.get("account_name")) : "";
    }

    private Map<String, Object> call(String method, Map<String, Object> body) {
        Map<String, Object> answer;
        try {
            answer = rest.post().uri("/" + method).contentType(MediaType.APPLICATION_JSON).body(body).exchange((req, res) -> res.bodyTo(MAP));
        } catch (RestClientException e) {
            throw new ZaloBotApiException(0, String.valueOf(e.getMessage()).replace(token, "***"), true);
        }
        if (answer == null) throw new ZaloBotApiException(0, ZaloBotConstants.EMPTY_RESPONSE, true);
        if (Boolean.TRUE.equals(answer.get("ok"))) return answer;
        int code = answer.get("error_code") instanceof Number number ? number.intValue() : 0;
        throw new ZaloBotApiException(code, String.valueOf(answer.get("description")).replace(token, "***"), false);
    }
}
