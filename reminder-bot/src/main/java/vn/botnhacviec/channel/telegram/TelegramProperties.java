package vn.botnhacviec.channel.telegram;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Kết nối bot Telegram: mã bot, cách nhận tin (polling hoặc webhook). */
@ConfigurationProperties(prefix = "app.telegram")
public record TelegramProperties(
        @DefaultValue("true") boolean enabled,
        String token,
        String username,
        @DefaultValue("polling") String mode,
        String webhookSecret,
        @DefaultValue("https://api.telegram.org") String apiUrl
) {
    public boolean active() {
        return enabled && token != null && !token.isBlank();
    }

    public boolean webhookMode() {
        return "webhook".equalsIgnoreCase(mode);
    }
}
