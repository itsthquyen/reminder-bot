package vn.botnhacviec.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Ghi chú cá nhân. Nội dung và ảnh được mã hóa AES-GCM bằng {@code encryptionKey} (base64 32 byte).
 *
 * @param requireKey true (server) = bắt buộc có NOTES_ENCRYPTION_KEY; false (máy cá nhân) = tự tạo file khóa
 */
@ConfigurationProperties(prefix = "app.notes")
public record NotesProperties(
        String encryptionKey,
        @DefaultValue("./data") String dataDir,
        @DefaultValue("false") boolean requireKey
) {
}
