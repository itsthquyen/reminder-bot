package vn.botnhacviec.note.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Trợ lý AI (Claude). Tắt thì bot vẫn lưu/tìm ghi chú theo từ khóa.
 *
 * @param apiKey để trống thì SDK tự tìm: biến môi trường ANTHROPIC_API_KEY hoặc đăng nhập bằng `ant auth login`
 * @param model  cho câu lạ và trợ lý ghi chú, mặc định claude-opus-5-6. Dịch tin có model riêng ở app.news-watch.model
 * @param effort low | medium | high
 * @param notes  cho AI đọc ghi chú và ảnh. Tách riêng vì phần này gửi cả sổ ghi chú đi, không chỉ một câu đã che tên
 */
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
        @DefaultValue("false") boolean enabled,
        String apiKey,
        @DefaultValue("claude-opus-5-6") String model,
        @DefaultValue("medium") String effort,
        @DefaultValue("300") int maxNotesInContext,
        @DefaultValue("false") boolean notes
) {
}
