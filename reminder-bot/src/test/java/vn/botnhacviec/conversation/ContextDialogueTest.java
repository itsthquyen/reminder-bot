package vn.botnhacviec.conversation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ContextTalkService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hội thoại mà câu cuối chỉ hiểu được khi nhớ các câu trước (corpus/context-talk). Bot chạy cả đoạn, rồi so dữ liệu thật.
 * -Dcontext.set=day|do|khoa chọn tập, -Dcontext.step=n lấy 1 trên n đoạn. Tập khóa chỉ in tổng số.
 */
class ContextDialogueTest extends PhraseCheck {

    private static final Path CORPUS = Path.of(System.getProperty("context.file", "src/test/resources/corpus/context-talk/dialogues.psv"));

    private record Row(String set, String situation, String act, String kind, Phrase phrase) {}

    /** Hỏi lại mà nút có đúng việc thì cũng là hiểu. */
    @Override
    String heard(OutgoingMessage message) {
        return message.text() + message.buttons().stream().flatMap(List::stream).map(b -> " [" + b.label() + "]").collect(Collectors.joining());
    }

    @Autowired private ContextTalkService talk;
    private final List<String> states = new ArrayList<>();

    @Override
    void beforeLast(Phrase phrase, String chat) {
        var account = db.queryForList("select id from channel_account where external_user_id=?", Long.class, chat);
        if (!account.isEmpty()) states.add(phrase.group() + "\t" + String.join(",", talk.state(account.getFirst())));
    }

    @Test
    void understandsWhatWasSaidBefore() throws Exception {
        String set = Map.of("day", "dạy", "do", "đo", "khoa", "khóa").get(System.getProperty("context.set", "do"));
        int step = Integer.getInteger("context.step", 8), offset = Integer.getInteger("context.offset", 0);
        var rows = rows().stream().filter(r -> r.set().equals(set)).toList();
        Map<String, int[]> byKind = new TreeMap<>(), byAct = new TreeMap<>();
        int[] total = new int[3];
        var report = new ArrayList<String>();
        for (int i = offset; i < rows.size(); i += step) {
            var row = rows.get(i);
            var actual = new String[2];
            var result = check(row.phrase(), actual);
            total[result.ordinal()]++;
            byKind.computeIfAbsent(row.kind(), k -> new int[3])[result.ordinal()]++;
            byAct.computeIfAbsent(row.situation() + " " + row.act(), k -> new int[3])[result.ordinal()]++;
            if (!set.equals("khóa")) report.add(String.join("\t", result.name(), row.situation(), row.act(), row.phrase().talk(), row.phrase().state() + " | " + row.phrase().reply(), actual[0], actual[1]));
        }
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target/context-states-" + System.getProperty("context.set", "do") + "-" + offset + ".tsv"), states);
        if (!report.isEmpty()) Files.write(Path.of("target/context-report-" + System.getProperty("context.set", "do") + "-" + offset + ".tsv"), report);
        var summary = new ArrayList<String>();
        byKind.forEach((k, n) -> summary.add("kiểu\t" + k + "\t" + n[0] + "\t" + n[1] + "\t" + n[2]));
        if (!set.equals("khóa")) byAct.forEach((k, n) -> summary.add("việc\t" + k + "\t" + n[0] + "\t" + n[1] + "\t" + n[2]));
        summary.add("tổng\t" + set + "\t" + total[0] + "\t" + total[1] + "\t" + total[2]);
        Files.write(Path.of("target/context-summary-" + System.getProperty("context.set", "do") + "-" + offset + ".tsv"), summary);
        assertThat(total[0]).isGreaterThan(0);
    }

    private static List<Row> rows() throws Exception {
        return Files.readAllLines(CORPUS).stream().filter(l -> !l.isBlank() && !l.startsWith("#")).map(l -> l.split("\\|", 9))
                .map(c -> new Row(c[1], c[2], c[3], c[4], new Phrase(false, c[2], c[6], c[7], c[8]))).toList();
    }
}
