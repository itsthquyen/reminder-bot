package vn.botnhacviec.channel.zalo;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Zalo Official Account (Open API v3). Thông số giới hạn tin (khung tương tác) thay đổi theo chính sách Zalo:
 * kiểm tra lại tài liệu khi triển khai.
 */
@ConfigurationProperties(prefix = "app.zalo")
public record ZaloProperties(
        @DefaultValue("false") boolean enabled,
        String appId,
        String appSecret,
        String oaSecretKey,
        @DefaultValue("https://openapi.zalo.me") String apiUrl,
        @DefaultValue("https://oauth.zaloapp.com") String oauthUrl,
        @DefaultValue("7d") Duration messagingWindow
) {
    public boolean active() {
        return enabled && appId != null && !appId.isBlank() && appSecret != null && !appSecret.isBlank();
    }
}
