package vn.botnhacviec.account.utils;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.ObjectMapper;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Kiểm tra dữ liệu đăng nhập của Telegram Mini App ({@code Telegram.WebApp.initData}).
 * Theo tài liệu Telegram: secret = HMAC_SHA256(key="WebAppData", data=bot_token);
 * hash = hex(HMAC_SHA256(key=secret, data=data_check_string)), với data_check_string là các cặp key=value
 * (trừ hash) sắp xếp theo key, nối bằng xuống dòng.
 */
public final class TelegramInitData {

    private TelegramInitData() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TgUser(long id,
                         @JsonProperty("first_name") String firstName,
                         @JsonProperty("last_name") String lastName,
                         String username) {
        public String displayName() {
            String n = (firstName == null ? "" : firstName) + (lastName == null ? "" : " " + lastName);
            return n.isBlank() ? username : n.strip();
        }
    }

    public static Optional<TgUser> validate(String initData, String botToken, Instant now, Duration maxAge,
                                            ObjectMapper json) {
        if (initData == null || initData.isBlank() || botToken == null || botToken.isBlank()) {
            return Optional.empty();
        }
        TreeMap<String, String> fields = new TreeMap<>();
        for (String pair : initData.split("&")) {
            int i = pair.indexOf('=');
            if (i <= 0) {
                continue;
            }
            try {
                if (fields.put(URLDecoder.decode(pair.substring(0, i), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8)) != null) return Optional.empty();
            } catch (IllegalArgumentException malformed) {
                return Optional.empty();
            }
        }
        String hash = fields.remove("hash");
        if (hash == null) {
            return Optional.empty();
        }
        String check = fields.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("\n"));
        byte[] secret = hmac("WebAppData".getBytes(StandardCharsets.UTF_8), botToken);
        String expected = HexFormat.of().formatHex(hmac(secret, check));
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                hash.toLowerCase().getBytes(StandardCharsets.US_ASCII))) {
            return Optional.empty();
        }
        try {
            long authDate = Long.parseLong(fields.getOrDefault("auth_date", "0"));
            if (Instant.ofEpochSecond(authDate).plus(maxAge).isBefore(now)) {
                return Optional.empty(); // dữ liệu quá cũ → có thể bị dùng lại
            }
            String user = fields.get("user");
            return user == null ? Optional.empty() : Optional.of(json.readValue(user, TgUser.class));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public static byte[] hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
