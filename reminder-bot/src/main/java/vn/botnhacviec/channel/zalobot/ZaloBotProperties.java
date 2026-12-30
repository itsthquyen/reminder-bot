package vn.botnhacviec.channel.zalobot;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Zalo Bot Platform, khác với Zalo OA: có token như Telegram, không cần OA đã xác thực. */
@ConfigurationProperties(prefix = "app.zalo-bot")
public record ZaloBotProperties(
        @DefaultValue("false") boolean enabled,
        String token,
        String webhookSecret,
        @DefaultValue("https://bot-api.zaloplatforms.com") String apiUrl
) {
}
