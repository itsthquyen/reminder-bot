package vn.botnhacviec.note.client;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaBase64ImageSource;
import com.anthropic.models.beta.messages.BetaCacheControlEphemeral;
import com.anthropic.models.beta.messages.BetaContentBlock;
import com.anthropic.models.beta.messages.BetaContentBlockParam;
import com.anthropic.models.beta.messages.BetaImageBlockParam;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlockParam;
import com.anthropic.models.beta.messages.MessageCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.botnhacviec.config.AppProperties;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Gọi Claude qua SDK Java chính thức của Anthropic.
 * <ul>
 *   <li>Model mặc định {@code claude-opus-5-5}; đổi bằng AI_MODEL.</li>
 *   <li>Bật "fallbacks" phía server: nếu model chính từ chối một yêu cầu, API tự chuyển sang model khác phù hợp.</li>
 *   <li>Phần chỉ dẫn + dữ liệu ghi chú được đánh dấu cache → hỏi liên tục rẻ và nhanh hơn.</li>
 * </ul>
 */
public class AnthropicClaudeClient implements ClaudeClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicClaudeClient.class);

    private static final String IMAGE_PROMPT = """
            Đây là ảnh người dùng lưu làm ghi chú cá nhân để sau này tìm lại.%s
            Hãy viết bằng tiếng Việt, chữ thuần (không Markdown), tối đa khoảng 1200 ký tự:
            - Dòng đầu: tiêu đề ngắn cho biết ảnh là gì (vd "Hóa đơn tiền điện tháng 11/2026", "Căn cước công dân").
            - Sau đó: chép lại các chữ, số, ngày tháng, số tiền, tên, địa chỉ quan trọng đọc được trong ảnh.
            - Cuối cùng: một câu mô tả nội dung ảnh nếu ảnh không có chữ.
            Chỉ ghi những gì thấy trong ảnh, không đoán.""";

    private final AnthropicClient client;
    private final AppProperties.Ai cfg;

    public AnthropicClaudeClient(AppProperties.Ai cfg) {
        this(cfg, cfg.apiKey() != null && !cfg.apiKey().isBlank()
                ? AnthropicOkHttpClient.builder().apiKey(cfg.apiKey()).build()
                // Không có ANTHROPIC_API_KEY thì SDK tự dùng thông tin đăng nhập của `ant auth login` (nếu có)
                : AnthropicOkHttpClient.fromEnv());
    }

    /** Dùng trong test: truyền client trỏ tới server giả. */
    public AnthropicClaudeClient(AppProperties.Ai cfg, AnthropicClient client) {
        this.cfg = cfg;
        this.client = client;
        log.info("✅ Trợ lý AI: dùng model {}", cfg.model());
    }

    @Override
    public Optional<String> describeImage(byte[] image, String mediaType, String caption) {
        String cap = caption == null || caption.isBlank() ? "" : "\nNgười dùng ghi chú kèm ảnh: \"" + caption + "\"";
        BetaImageBlockParam img = BetaImageBlockParam.builder()
                .source(BetaBase64ImageSource.builder()
                        .data(Base64.getEncoder().encodeToString(image))
                        .mediaType(BetaBase64ImageSource.MediaType.of(mediaType))
                        .build())
                .build();
        MessageCreateParams params = base()
                .addUserMessageOfContentBlockParams(List.of(
                        BetaContentBlockParam.ofImage(img),
                        BetaContentBlockParam.ofText(IMAGE_PROMPT.formatted(cap))))
                .build();
        return call(params);
    }

    @Override
    public Optional<String> answer(String system, String knowledge, String conversation, String question) {
        List<BetaContentBlockParam> content = new ArrayList<>();
        // Dữ liệu ghi chú đứng trước, gắn cache: các câu hỏi sau dùng lại phần đã cache
        content.add(BetaContentBlockParam.ofText(BetaTextBlockParam.builder()
                .text(knowledge)
                .cacheControl(BetaCacheControlEphemeral.builder().build())
                .build()));
        if (conversation != null && !conversation.isBlank()) {
            content.add(BetaContentBlockParam.ofText("Hội thoại gần đây:\n" + conversation));
        }
        content.add(BetaContentBlockParam.ofText("Câu hỏi: " + question));
        MessageCreateParams params = base()
                .systemOfBetaTextBlockParams(List.of(BetaTextBlockParam.builder()
                        .text(system)
                        .cacheControl(BetaCacheControlEphemeral.builder().build())
                        .build()))
                .addUserMessageOfContentBlockParams(content)
                .build();
        return call(params);
    }

    private MessageCreateParams.Builder base() {
        MessageCreateParams.Builder b = MessageCreateParams.builder()
                .model(cfg.model())
                .maxTokens(16000L)
                .outputConfig(BetaOutputConfig.builder().effort(effort()).build());
        if (supportsServerFallbacks(cfg.model())) {
            b.fallbacksDefault().addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01);
        }
        return b;
    }

    private Optional<String> call(MessageCreateParams params) {
        BetaMessage msg = client.beta().messages().create(params);
        if (msg.stopReason().map(BetaStopReason.REFUSAL::equals).orElse(false)) {
            log.warn("Claude từ chối yêu cầu");
            return Optional.empty();
        }
        String text = msg.content().stream()
                .map(BetaContentBlock::text)
                .flatMap(Optional::stream)
                .map(t -> t.text())
                .collect(Collectors.joining("\n"))
                .strip();
        return text.isEmpty() ? Optional.empty() : Optional.of(text);
    }

    private BetaOutputConfig.Effort effort() {
        return switch (cfg.effort().toLowerCase(Locale.ROOT)) {
            case "low" -> BetaOutputConfig.Effort.LOW;
            case "high" -> BetaOutputConfig.Effort.HIGH;
            default -> BetaOutputConfig.Effort.MEDIUM;
        };
    }

    /** Các model có fallback phía server (Haiku thì không). */
    public static boolean supportsServerFallbacks(String model) {
        return model.startsWith("claude-opus-5") || model.startsWith("claude-sonnet-5-5")
                || model.startsWith("claude-fable-5");
    }
}
