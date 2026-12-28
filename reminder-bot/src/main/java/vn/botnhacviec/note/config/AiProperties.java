package vn.botnhacviec.note.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Trợ lý AI (Claude). Tắt thì bot vẫn lưu/tìm ghi chú theo từ khóa.
 *
 * @param apiKey để trống thì SDK tự tìm: biến môi trường ANTHROPIC_API_KEY hoặc đăng nhập bằng `ant auth login`
 * @param model  mặc định claude-opus-5-5; đổi sang claude-haiku-5-5 nếu muốn rẻ hơn nhiều
 * @param effort low | medium | high
 */
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
        @DefaultValue("false") boolean enabled,
        String apiKey,
        @DefaultValue("claude-opus-5-5") String model,
        @DefaultValue("medium") String effort,
        @DefaultValue("300") int maxNotesInContext
) {
}
