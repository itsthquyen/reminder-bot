package vn.botnhacviec.assistant;

import vn.botnhacviec.common.service.impl.CryptoServiceImpl;
import org.junit.jupiter.api.Test;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.note.client.AnthropicClaudeClient;
import vn.botnhacviec.note.utils.ImageTypeDetector;
import vn.botnhacviec.note.utils.NoteSearchRanker;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssistantUnitTest {

    private static AppProperties.Notes notesCfg(String key) {
        return new AppProperties.Notes(key, "target/test-data", true);
    }

    private static AppProperties props(String key) {
        return new AppProperties("http://localhost", "Asia/Ho_Chi_Minh", null, null, null, null, null,
                new AppProperties.Ai(false, null, "claude-opus-5-5", "medium", 300), notesCfg(key));
    }

    private static final String KEY_A = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String KEY_B = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void encryptsAndDecryptsWithRandomIv() {
        CryptoService c = new CryptoServiceImpl(props(KEY_A));
        String e1 = c.encryptText("mật khẩu: 123");
        String e2 = c.encryptText("mật khẩu: 123");
        assertThat(e1).isNotEqualTo(e2).doesNotContain("123");
        assertThat(c.decryptText(e1)).isEqualTo("mật khẩu: 123");
        assertThat(c.decryptText(null)).isNull();
    }

    @Test
    void wrongKeyCannotDecrypt() {
        String e = new CryptoServiceImpl(props(KEY_A)).encryptText("bí mật");
        assertThatThrownBy(() -> new CryptoServiceImpl(props(KEY_B)).decryptText(e))
                .hasMessageContaining("Giải mã thất bại");
    }

    @Test
    void requiresKeyOnServer() {
        assertThatThrownBy(() -> new CryptoServiceImpl(props(null))).hasMessageContaining("NOTES_ENCRYPTION_KEY");
        assertThatThrownBy(() -> new CryptoServiceImpl(props(Base64.getEncoder().encodeToString(new byte[16]))))
                .hasMessageContaining("32 byte");
    }

    @Test
    void keywordsIgnoreAccentsAndStopwords() {
        assertThat(NoteSearchRanker.keywords("Pass mạng nhà Nam là gì nhỉ?")).containsExactly("pass", "mang", "nha", "nam");
        assertThat(NoteSearchRanker.keywords("số 5")).contains("so", "5");
    }

    @Test
    void detectsImageType() {
        assertThat(ImageTypeDetector.mediaType(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0, 0, 0, 0})).isEqualTo("image/png");
        assertThat(ImageTypeDetector.mediaType(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})).isEqualTo("image/jpeg");
        assertThat(ImageTypeDetector.mediaType("RIFF0000WEBP".getBytes())).isEqualTo("image/webp");
    }

    @Test
    void serverFallbacksOnlyForSupportedModels() {
        assertThat(AnthropicClaudeClient.supportsServerFallbacks("claude-opus-5-5")).isTrue();
        assertThat(AnthropicClaudeClient.supportsServerFallbacks("claude-sonnet-5-5")).isTrue();
        assertThat(AnthropicClaudeClient.supportsServerFallbacks("claude-haiku-5-5")).isFalse();
    }
}
