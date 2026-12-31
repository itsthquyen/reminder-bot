package vn.botnhacviec.note.client;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.RequestOptions;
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
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.constants.AnthropicClaudeClientMessages;
import vn.botnhacviec.note.constants.AnthropicClaudeClientPatterns;
import vn.botnhacviec.note.constants.NoteLimits;
import vn.botnhacviec.note.dto.AiTask;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Gọi Claude qua SDK Java chính thức của Anthropic.
 * <ul>
 *   <li>Model chung đổi bằng AI_MODEL; việc nhỏ có thể chọn model riêng.</li>
 *   <li>Bật "fallbacks" phía server: nếu model chính từ chối một yêu cầu, API tự chuyển sang model khác phù hợp.</li>
 *   <li>Phần chỉ dẫn + dữ liệu ghi chú được đánh dấu cache → hỏi liên tục rẻ và nhanh hơn.</li>
 * </ul>
 */
public class AnthropicClaudeClient implements ClaudeClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicClaudeClient.class);

    private static final RequestOptions SHORT = RequestOptions.builder().timeout(NoteLimits.AI_TASK_TIMEOUT).build();

    private final AnthropicClient client;
    private final AiProperties cfg;

    public AnthropicClaudeClient(AiProperties cfg) {
        // Không có ANTHROPIC_API_KEY thì SDK tự dùng thông tin đăng nhập của `ant auth login` (nếu có)
        this(cfg, cfg.apiKey() != null && !cfg.apiKey().isBlank() ? AnthropicOkHttpClient.builder().apiKey(cfg.apiKey()).maxRetries(1).build()
                : AnthropicOkHttpClient.builder().fromEnv().maxRetries(1).build());
    }

    /** Dùng trong test: truyền client trỏ tới server giả. */
    public AnthropicClaudeClient(AiProperties cfg, AnthropicClient client) {
        this.cfg = cfg;
        this.client = client;
        log.info("✅ Trợ lý AI: dùng model {}", cfg.model());
    }

    @Override
    public Optional<String> describeImage(byte[] image, String mediaType, String caption) {
        String cap = caption == null || caption.isBlank() ? "" : AnthropicClaudeClientMessages.NGUOI_DUNG_GHI_CHU_KEM.formatted(caption);
        BetaImageBlockParam img = BetaImageBlockParam.builder()
                .source(BetaBase64ImageSource.builder()
                        .data(Base64.getEncoder().encodeToString(image))
                        .mediaType(BetaBase64ImageSource.MediaType.of(mediaType))
                        .build())
                .build();
        MessageCreateParams params = base()
                .addUserMessageOfContentBlockParams(List.of(
                        BetaContentBlockParam.ofImage(img),
                        BetaContentBlockParam.ofText(AnthropicClaudeClientPatterns.IMAGE_PROMPT.formatted(cap))))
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
            content.add(BetaContentBlockParam.ofText(AnthropicClaudeClientMessages.HOI_THOAI_GAN_DAY.formatted(conversation)));
        }
        content.add(BetaContentBlockParam.ofText(AnthropicClaudeClientMessages.CAU_HOI.formatted(question)));
        MessageCreateParams params = base()
                .systemOfBetaTextBlockParams(List.of(BetaTextBlockParam.builder()
                        .text(system)
                        .cacheControl(BetaCacheControlEphemeral.builder().build())
                        .build()))
                .addUserMessageOfContentBlockParams(content)
                .build();
        return call(params);
    }

    @Override
    public Optional<String> ask(AiTask task) {
        String model = task.model() == null || task.model().isBlank() ? cfg.model() : task.model();
        return read(client.beta().messages().create(base(model).system(task.system()).addUserMessage(task.text()).build(), SHORT));
    }

    private MessageCreateParams.Builder base() {
        return base(cfg.model());
    }

    private MessageCreateParams.Builder base(String model) {
        MessageCreateParams.Builder b = MessageCreateParams.builder()
                .model(model)
                .maxTokens(NoteLimits.MAX_AI_TOKENS)
                .outputConfig(BetaOutputConfig.builder().effort(effort()).build());
        if (supportsServerFallbacks(model)) {
            b.fallbacksDefault().addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01);
        }
        return b;
    }

    private Optional<String> call(MessageCreateParams params) {
        return read(client.beta().messages().create(params));
    }

    private static Optional<String> read(BetaMessage msg) {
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
        return model.startsWith("claude-opus-5") || model.startsWith("claude-sonnet-5-5") || model.startsWith("claude-sonnet-5-6")
                || model.startsWith("claude-fable-5");
    }
}
