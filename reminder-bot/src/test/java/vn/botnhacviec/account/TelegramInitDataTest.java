package vn.botnhacviec.account;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.botnhacviec.account.utils.TelegramInitData;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramInitDataTest {

    private static final String BOT_TOKEN = "123456:TEST-token";
    private static final Instant NOW = Instant.parse("2026-12-15T03:00:00Z");

    /** Tạo initData hợp lệ theo đúng cách Telegram ký. */
    private static String sign(Map<String, String> fields, String token) {
        TreeMap<String, String> sorted = new TreeMap<>(fields);
        String check = sorted.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("\n"));
        byte[] secret = TelegramInitData.hmac("WebAppData".getBytes(StandardCharsets.UTF_8), token);
        String hash = HexFormat.of().formatHex(TelegramInitData.hmac(secret, check));
        return sorted.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&")) + "&hash=" + hash;
    }

    private static Map<String, String> fields(long authDate) {
        return Map.of("auth_date", String.valueOf(authDate), "query_id", "AAE1",
                "user", "{\"id\":42,\"first_name\":\"Minh\",\"last_name\":\"Nguyễn\",\"username\":\"minh\"}");
    }

    @Test
    void acceptsValidData() {
        var u = TelegramInitData.validate(sign(fields(NOW.getEpochSecond() - 60), BOT_TOKEN), BOT_TOKEN, NOW,
                Duration.ofDays(1), JsonMapper.builder().build());
        assertThat(u).isPresent();
        assertThat(u.get().id()).isEqualTo(42);
        assertThat(u.get().displayName()).isEqualTo("Minh Nguyễn");
    }

    @Test
    void rejectsTamperedWrongTokenOrExpired() {
        var json = JsonMapper.builder().build();
        String good = sign(fields(NOW.getEpochSecond() - 60), BOT_TOKEN);
        assertThat(TelegramInitData.validate(good.replace("%22id%22%3A42", "%22id%22%3A43"), BOT_TOKEN, NOW, Duration.ofDays(1), json)).isEmpty();
        assertThat(TelegramInitData.validate(good, "999:other", NOW, Duration.ofDays(1), json)).isEmpty();
        String old = sign(fields(NOW.getEpochSecond() - 3 * 86400), BOT_TOKEN);
        assertThat(TelegramInitData.validate(old, BOT_TOKEN, NOW, Duration.ofDays(1), json)).isEmpty();
        assertThat(TelegramInitData.validate("", BOT_TOKEN, NOW, Duration.ofDays(1), json)).isEmpty();
    }
}
