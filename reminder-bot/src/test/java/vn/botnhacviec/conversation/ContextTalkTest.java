package vn.botnhacviec.conversation;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 1.500 đoạn hội thoại nối tiếp (corpus/context-1500.txt): mỗi đoạn một câu nối khác nhau.
 * Cứ 5 đoạn cất riêng 1: chỉ in tổng số, không in đoạn nào sai, để người sửa quy tắc không sửa theo đáp án.
 * Chi tiết 1.200 đoạn còn lại nằm ở target/context-report.tsv.
 */
class ContextTalkTest extends PhraseCheck {
    /** Mức tối thiểu đã đạt. Chỉ được nâng lên. */
    private static final int MIN_RIGHT = 1200, MIN_HELD_OUT = 288, MAX_WRONG = 0;

    @Test
    void followsTheConversation() throws Exception {
        var talks = load();
        assertThat(talks).hasSize(1500);
        var groups = new LinkedHashMap<String, int[]>();
        int[] open = new int[3], closed = new int[3];
        var report = new ArrayList<String>();
        for (int i = 0; i < talks.size(); i++) {
            var talk = talks.get(i);
            var actual = new String[2];
            Result result = check(talk, actual);
            boolean secret = i % 5 == 3;
            (secret ? closed : open)[result.ordinal()]++;
            if (secret) continue;
            groups.computeIfAbsent(talk.group(), k -> new int[3])[result.ordinal()]++;
            report.add(String.join("\t", result.name(), talk.group(), talk.talk(), talk.state() + " | " + talk.reply(), actual[0], actual[1]));
        }
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target/context-report.tsv"), report);
        groups.forEach((name, n) -> System.out.printf("CONTEXT %-40s đúng %3d  chưa hiểu %3d  ghi sai %3d%n", name, n[0], n[1], n[2]));
        System.out.printf("CONTEXT TOTAL 1.200 đoạn mở: đúng %d, chưa hiểu %d, ghi sai %d%n", open[0], open[1], open[2]);
        System.out.printf("CONTEXT TOTAL 300 đoạn cất riêng: đúng %d, chưa hiểu %d, ghi sai %d%n", closed[0], closed[1], closed[2]);
        assertThat(open[2] + closed[2]).as("Số đoạn ghi sai dữ liệu").isLessThanOrEqualTo(MAX_WRONG);
        assertThat(open[0]).as("Số đoạn đúng trong 1.200 đoạn mở").isGreaterThanOrEqualTo(MIN_RIGHT);
        assertThat(closed[0]).as("Số đoạn đúng trong 300 đoạn cất riêng").isGreaterThanOrEqualTo(MIN_HELD_OUT);
    }

    static List<Phrase> load() throws Exception {
        var out = new ArrayList<Phrase>();
        String group = "", state = "", reply = "";
        var openers = new ArrayList<String>();
        boolean fresh = false;
        int turn = 0;
        try (var in = Objects.requireNonNull(ContextTalkTest.class.getResourceAsStream("/corpus/context-1500.txt"))) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.startsWith("## ")) group = line.substring(3).strip();
                else if (line.startsWith("@ ")) {
                    if (!fresh) openers.clear();
                    fresh = true;
                    openers.add(line.substring(2));
                } else if (line.startsWith("= ")) {
                    String[] p = line.substring(2).split("\\|", 2);
                    state = p[0];
                    reply = p[1];
                } else if (line.startsWith("- ")) {
                    fresh = false;
                    String[] v = openers.get(turn++ % openers.size()).split("\\|");
                    String want = state, answer = reply;
                    for (int i = 1; i < v.length; i++) {
                        want = want.replace("{" + i + "}", v[i]);
                        answer = answer.replace("{" + i + "}", v[i]);
                    }
                    out.add(new Phrase(false, group, v[0] + " >> " + line.substring(2), want, answer));
                } else if (line.startsWith("+ ")) {
                    String[] p = line.substring(2).split("\\|", 3);
                    out.add(new Phrase(false, group, p[0], p[1], p[2]));
                }
            }
        }
        return out;
    }
}
