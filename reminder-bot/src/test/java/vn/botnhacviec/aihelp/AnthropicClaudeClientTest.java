package vn.botnhacviec.aihelp;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.botnhacviec.note.client.AnthropicClaudeClient;
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.dto.AiTask;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiểm tra đoạn gọi Claude bằng SDK thật nhưng trỏ tới server HTTP giả trên máy:
 * yêu cầu gửi đi đúng định dạng (ảnh base64, cache, fallbacks) và đọc đúng phản hồi. Không tốn phí API.
 */
class AnthropicClaudeClientTest {

    private HttpServer server;
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final List<Map<String, List<String>>> headers = new CopyOnWriteArrayList<>();
    private volatile String reply;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            bodies.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            headers.add(ex.getRequestHeaders());
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, out.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(out);
            }
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private AnthropicClaudeClient client(String model) {
        var http = AnthropicOkHttpClient.builder()
                .apiKey("test-key")
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .maxRetries(0)
                .build();
        return new AnthropicClaudeClient(new AiProperties(true, null, model, "medium", 300, true), http);
    }

    private static String message(String stopReason, String text) {
        return """
                {"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-5",
                 "content":[{"type":"thinking","thinking":"","signature":"x"},{"type":"text","text":%s}],
                 "stop_reason":"%s","stop_sequence":null,
                 "usage":{"input_tokens":10,"output_tokens":5}}"""
                .formatted(text == null ? "\"\"" : "\"" + text + "\"", stopReason);
    }

    @Test
    void describeImageSendsBase64ImageWithFallbacks() {
        reply = message("end_turn", "Hóa đơn điện tháng 11");
        var r = client("claude-opus-5-5").describeImage(new byte[]{1, 2, 3}, "image/jpeg", "hóa đơn");
        assertThat(r).hasValue("Hóa đơn điện tháng 11");
        String body = bodies.getFirst();
        assertThat(body).contains("\"model\":\"claude-opus-5-5\"")
                .contains("\"type\":\"image\"").contains("\"media_type\":\"image/jpeg\"").contains("\"data\":\"AQID\"")
                .contains("\"fallbacks\":\"default\"").contains("\"effort\":\"medium\"")
                .contains("hóa đơn");
        assertThat(String.join(",", headers.getFirst().getOrDefault("Anthropic-beta", List.of())))
                .contains("server-side-fallback-2026-07-01");
    }

    @Test
    void answerCachesSystemAndKnowledgeAndSkipsThinking() {
        reply = message("end_turn", "Mật khẩu là 123 (ghi chú #1)");
        var r = client("claude-opus-5-5").answer("SYSTEM", "KNOWLEDGE", "", "pass?");
        assertThat(r).hasValue("Mật khẩu là 123 (ghi chú #1)");
        String body = bodies.getFirst();
        assertThat(body).contains("SYSTEM").contains("KNOWLEDGE").contains("Câu hỏi: pass?")
                .contains("\"cache_control\":{\"type\":\"ephemeral\"}");
    }

    @Test
    void refusalReturnsEmpty() {
        reply = message("refusal", "");
        assertThat(client("claude-opus-5-5").answer("S", "K", "", "q")).isEmpty();
    }

    /** Việc nhỏ chọn model riêng: dịch tin bằng Haiku trong khi bot dùng Opus. Haiku không có đường dự phòng phía máy chủ. */
    @Test
    void aSmallTaskPicksItsOwnModelAndSendsNothingElse() {
        reply = message("end_turn", "Dòng một\\nDòng hai");
        var client = client("claude-opus-5-6");
        assertThat(client.ask(new AiTask("claude-haiku-5-5", "LỜI DẶN", "<tin>x</tin>"))).hasValue("Dòng một\nDòng hai");
        assertThat(bodies.getFirst()).contains("\"model\":\"claude-haiku-5-5\"", "LỜI DẶN", "<tin>x</tin>", "\"effort\":\"medium\"")
                .doesNotContain("fallbacks", "cache_control", "temperature", "thinking");
        client.ask(new AiTask(null, "S", "T"));
        assertThat(bodies.get(1)).contains("\"model\":\"claude-opus-5-6\"", "\"fallbacks\":\"default\"");
        reply = message("refusal", "");
        assertThat(client.ask(new AiTask(null, "S", "T"))).isEmpty();
    }

    @Test
    void haikuHasNoServerFallbacks() {
        reply = message("end_turn", "ok");
        client("claude-haiku-5-5").answer("S", "K", "", "q");
        assertThat(bodies.getFirst()).doesNotContain("fallbacks");
    }
}
