package vn.botnhacviec;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.ConversationService;
import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Thước đo 500 câu đời thường (corpus/field-500.psv). Ba kết quả tách riêng: đúng, chưa hiểu, ghi sai.
 * 100 câu được cất riêng: chỉ in tổng số, không in câu nào sai, để người sửa quy tắc không sửa theo đáp án.
 * Chi tiết các câu còn lại nằm ở target/field-report.tsv.
 */
class FieldPhrasesTest extends PhraseCheck {
    /** Mức tối thiểu đã đạt. Chỉ được nâng lên. */
    private static final int MIN_RIGHT = 400, MIN_HELD_OUT = 89, MAX_WRONG = 0;

    @Test
    void understandsEverydayPhrases() throws Exception {
        var phrases = load();
        assertThat(phrases).hasSize(500);
        var held = heldOut(phrases);
        assertThat(held).hasSize(100);
        var groups = new LinkedHashMap<String, int[]>();
        int[] open = new int[3], closed = new int[3];
        var report = new ArrayList<String>();
        for (var phrase : phrases) {
            var actual = new String[2];
            Result result = check(phrase, actual);
            boolean secret = held.contains(phrase);
            (secret ? closed : open)[result.ordinal()]++;
            groups.computeIfAbsent(phrase.group(), k -> new int[3])[result.ordinal()]++;
            if (!secret) report.add(String.join("\t", result.name(), phrase.group(), phrase.talk(),
                    phrase.state() + " | " + phrase.reply(), actual[0], actual[1]));
        }
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target/field-report.tsv"), report);
        groups.forEach((name, n) -> System.out.printf("FIELD %-24s đúng %3d  chưa hiểu %3d  ghi sai %3d%n", name, n[0], n[1], n[2]));
        System.out.printf("FIELD TOTAL 400 câu mở: đúng %d, chưa hiểu %d, ghi sai %d%n", open[0], open[1], open[2]);
        System.out.printf("FIELD TOTAL 100 câu cất riêng: đúng %d, chưa hiểu %d, ghi sai %d%n", closed[0], closed[1], closed[2]);
        assertThat(open[2] + closed[2]).as("Số câu ghi sai dữ liệu").isLessThanOrEqualTo(MAX_WRONG);
        assertThat(open[0]).as("Số câu đúng trong 400 câu mở").isGreaterThanOrEqualTo(MIN_RIGHT);
        assertThat(closed[0]).as("Số câu đúng trong 100 câu cất riêng").isGreaterThanOrEqualTo(MIN_HELD_OUT);
    }

    private static List<Phrase> load() throws Exception {
        var out = new ArrayList<Phrase>();
        try (var in = Objects.requireNonNull(FieldPhrasesTest.class.getResourceAsStream("/corpus/field-500.psv"))) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                boolean measured = line.startsWith("*");
                String[] p = line.substring(measured ? 1 : 0).split("\\|", 4);
                out.add(new Phrase(measured, p[0], p[1], p[2], p[3]));
            }
        }
        return out;
    }

    /** Rải đều 100 câu trong 375 câu chưa từng đo. */
    private static Set<Phrase> heldOut(List<Phrase> all) {
        var fresh = all.stream().filter(p -> !p.measured()).toList();
        var out = new HashSet<Phrase>();
        for (int i = 0; i < fresh.size(); i++)
            if ((i + 1) * 100 / fresh.size() > i * 100 / fresh.size()) out.add(fresh.get(i));
        return out;
    }
}
