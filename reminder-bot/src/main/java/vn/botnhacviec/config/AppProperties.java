package vn.botnhacviec.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.time.ZoneId;

/** Toàn bộ cấu hình riêng của ứng dụng (tiền tố {@code app.} trong application.yml). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("http://localhost:8080") String baseUrl,
        @DefaultValue("Asia/Ho_Chi_Minh") String defaultTimezone,
        @DefaultValue Scheduler scheduler,
        @DefaultValue Telegram telegram,
        @DefaultValue Zalo zalo,
        @DefaultValue Billing billing,
        String adminKey,
        @DefaultValue Ai ai,
        @DefaultValue Notes notes
) {

    /**
     * Trợ lý AI (Claude). Tắt thì bot vẫn lưu/tìm ghi chú theo từ khóa.
     *
     * @param apiKey để trống thì SDK tự tìm: biến môi trường ANTHROPIC_API_KEY hoặc đăng nhập bằng `ant auth login`
     * @param model  mặc định claude-opus-5-5; đổi sang claude-haiku-5-5 nếu muốn rẻ hơn nhiều
     * @param effort low | medium | high
     */
    public record Ai(
            @DefaultValue("false") boolean enabled,
            String apiKey,
            @DefaultValue("claude-opus-5-5") String model,
            @DefaultValue("medium") String effort,
            @DefaultValue("300") int maxNotesInContext
    ) {
    }

    /**
     * Ghi chú cá nhân. Nội dung và ảnh được mã hóa AES-GCM bằng {@code encryptionKey} (base64 32 byte).
     *
     * @param requireKey true (server) = bắt buộc có NOTES_ENCRYPTION_KEY; false (máy cá nhân) = tự tạo file khóa
     */
    public record Notes(
            String encryptionKey,
            @DefaultValue("./data") String dataDir,
            @DefaultValue("false") boolean requireKey
    ) {
    }

    /**
     * Zalo Official Account (Open API v3). Thông số giới hạn tin (khung tương tác) thay đổi theo chính sách Zalo:
     * kiểm tra lại tài liệu khi triển khai.
     */
    public record Zalo(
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

    public ZoneId defaultZone() {
        return ZoneId.of(defaultTimezone);
    }

    public record Scheduler(
            @DefaultValue("true") boolean enabled,
            @DefaultValue("30s") Duration pollInterval,
            @DefaultValue("50") int batchSize,
            @DefaultValue("3") int maxAttempts,
            @DefaultValue("5m") Duration stuckAfter
    ) {
    }

    public record Telegram(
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

    public record Billing(
            @DefaultValue("false") boolean enforceLimits,
            @DefaultValue("5") int freePendingReminders,
            @DefaultValue("1") int freeRecurringReminders
    ) {
    }
}
