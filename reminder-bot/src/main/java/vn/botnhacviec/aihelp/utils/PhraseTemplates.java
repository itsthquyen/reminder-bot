package vn.botnhacviec.aihelp.utils;

import vn.botnhacviec.aihelp.dto.PhraseLesson;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static vn.botnhacviec.aihelp.constants.PhraseTemplatePatterns.*;

/** Biến một cặp câu đã xác nhận thành mẫu, và áp mẫu đó cho câu sau. Cả hai vế đều đã che tên. */
public final class PhraseTemplates {

    private PhraseTemplates() {
    }

    private static String key(String masked) {
        return ENDING.matcher(SPACES.matcher(ChatLanguage.fold(masked).strip()).replaceAll(" ")).replaceFirst("");
    }

    /** Số chỉ có ở một vế thì giữ nguyên: không biết nó nói gì nên lần sau phải đúng y như vậy mới tính. */
    public static PhraseLesson of(String masked, String command) {
        String phrase = key(masked);
        var inCommand = new HashSet<>(numbers(command));
        List<String> shared = numbers(phrase).stream().filter(inCommand::contains).distinct().toList();
        return new PhraseLesson(slots(phrase, shared), slots(command, shared));
    }

    /** Câu lệnh có số, và số nào cũng có trong câu người dùng nói. */
    public static boolean numbersWithin(String command, String said) {
        var used = numbers(command);
        return !used.isEmpty() && new HashSet<>(numbers(said)).containsAll(used);
    }

    private static List<String> numbers(String text) {
        List<String> out = new ArrayList<>();
        Matcher number = NUMBER.matcher(text);
        while (number.find()) out.add(number.group());
        return out;
    }

    private static String slots(String text, List<String> shared) {
        return NUMBER.matcher(text).replaceAll(m -> {
            int at = shared.indexOf(m.group());
            return Matcher.quoteReplacement(at < 0 ? m.group() : SLOT_TEXT.formatted(at + 1));
        });
    }

    /** Câu lệnh cho câu mới, vẫn còn che tên. Rỗng khi câu không khớp mẫu. */
    public static Optional<String> apply(PhraseLesson lesson, String masked) {
        Matcher match = pattern(lesson.phrase()).matcher(key(masked));
        if (!match.matches()) return Optional.empty();
        String out = lesson.command();
        for (int i = 1; i <= match.groupCount(); i++) out = out.replace(SLOT_TEXT.formatted(i), match.group(i));
        return Optional.of(out);
    }

    /** Các ô được đánh số theo thứ tự xuất hiện, nên ô thứ n cũng là nhóm thứ n. Ô lặp lại thì phải cùng một số. */
    private static Pattern pattern(String phrase) {
        var out = new StringBuilder();
        Set<String> seen = new HashSet<>();
        Matcher slot = SLOT.matcher(phrase);
        int from = 0;
        while (slot.find()) {
            out.append(Pattern.quote(phrase.substring(from, slot.start()))).append(seen.add(slot.group(1)) ? ANY_NUMBER : "\\" + slot.group(1));
            from = slot.end();
        }
        return Pattern.compile(out.append(Pattern.quote(phrase.substring(from))).toString());
    }
}
