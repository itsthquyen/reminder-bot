package vn.botnhacviec.aihelp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.botnhacviec.aihelp.constants.AiHelpMessages;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.note.client.AnthropicClaudeClient;
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.dto.AiTask;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * So các model trên cùng bộ câu khó để chọn loại rẻ nhất đạt ngưỡng. Gọi API thật và tốn tiền nên mặc định không chạy:
 * mvn test -Dtest=AiModelCompareTest -Dai.compare=claude-haiku-5-5,claude-opus-5-5
 */
class AiModelCompareTest {

    private static final Path SENTENCES = Path.of("src/test/resources/corpus/ai-hard/cau-kho.psv");

    @Test
    @EnabledIfSystemProperty(named = "ai.compare", matches = ".+")
    void compare() throws Exception {
        var rows = Files.readAllLines(SENTENCES).stream().filter(l -> !l.isBlank() && !l.startsWith("#")).map(l -> l.split("\\|")).toList();
        for (String model : System.getProperty("ai.compare").split(",")) {
            var client = new AnthropicClaudeClient(new AiProperties(true, System.getenv("ANTHROPIC_API_KEY"), model.strip(), "low", 0, false));
            int right = 0, wrongWrite = 0;
            long started = System.nanoTime();
            for (String[] row : rows) {
                String answer = client.ask(new AiTask(null, AiHelpMessages.PROMPT, AiHelpMessages.QUESTION.formatted(row[0])))
                        .orElse(AiHelpMessages.NOTHING).strip();
                boolean ok = matches(row[1], answer);
                if (ok) right++;
                else {
                    if (!answer.startsWith(AiHelpMessages.NOTHING)) wrongWrite++;
                    System.out.printf("  %s%n    muốn: %s%n    được: %s%n", row[0], row[1], answer);
                }
            }
            System.out.printf("%s: đúng %d/%d, hiểu sai %d, trung bình %d ms một câu%n", model, right, rows.size(), wrongWrite,
                    (System.nanoTime() - started) / 1_000_000 / rows.size());
        }
    }

    /** Dấu * khớp đoạn chữ bất kỳ. */
    static boolean matches(String wanted, String answer) {
        String pattern = Arrays.stream(ChatLanguage.fold(wanted).split("\\*", -1)).map(java.util.regex.Pattern::quote).collect(Collectors.joining(".*"));
        return ChatLanguage.fold(answer).matches(pattern);
    }

    @Test
    void theScorerItself() {
        assertThatMatches("chi * 50k", "chi ăn trưa 50k", true);
        assertThatMatches("chi * 50k", "chi ăn trưa 500k", false);
        assertThatMatches("KHONG", "chi áo 300k", false);
    }

    private static void assertThatMatches(String wanted, String answer, boolean expected) {
        org.assertj.core.api.Assertions.assertThat(matches(wanted, answer)).as(answer).isEqualTo(expected);
    }
}
