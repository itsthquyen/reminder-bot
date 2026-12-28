package vn.botnhacviec.messagedraft.service.impl;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messagedraft.constants.DraftConstants;
import vn.botnhacviec.messagedraft.constants.DraftKind;
import vn.botnhacviec.messagedraft.constants.DraftMessages;
import vn.botnhacviec.messagedraft.constants.DraftTone;
import vn.botnhacviec.messagedraft.constants.DraftWords;
import vn.botnhacviec.messagedraft.dto.Draft;
import vn.botnhacviec.messagedraft.service.DraftWriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static vn.botnhacviec.messagedraft.constants.DraftPatterns.*;

@Service
public class DraftWriterImpl implements DraftWriter {

    private static final String LINE_BREAK = " / ";
    private static final String ENGLISH_SUFFIX = "_en";

    private final Map<String, List<String>> templates = new HashMap<>();

    public DraftWriterImpl() {
        try {
            String key = "";
            for (String line : new ClassPathResource(DraftConstants.TEMPLATES).getContentAsString(StandardCharsets.UTF_8).lines().toList()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                Matcher section = SECTION.matcher(line.strip());
                if (section.matches()) key = section.group(1) + "|" + section.group(2);
                else templates.computeIfAbsent(key, k -> new ArrayList<>()).add(line.strip());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Hết mẫu của giọng này thì mượn mẫu lịch sự rồi thân mật, để “mẫu khác đi” luôn có cái mới. */
    private List<String> templates(Draft draft) {
        var out = new ArrayList<>(templates.getOrDefault(draft.kind().code() + "|" + draft.tone().code(), List.of()));
        if (draft.tone() == DraftTone.ENGLISH && !out.isEmpty()) return out;
        for (var tone : List.of(DraftTone.POLITE, DraftTone.CLOSE, DraftTone.GENTLE, DraftTone.SHORT)) templates.getOrDefault(draft.kind()
                .code() + "|" + tone.code(), List.of()).stream().filter(t -> !out.contains(t)).forEach(out::add);
        return out;
    }

    @Override
    public int variants(Draft draft) {
        return templates(draft).size();
    }

    @Override
    public String write(Draft draft) {
        var all = templates(draft);
        String text = all.get(Math.floorMod(draft.index(), all.size()));
        for (String extra : draft.extras()) text = insert(text, DraftMessages.EXTRA.formatted(extra));
        text = fill(text, values(draft));
        if (!draft.get(Draft.DROP_LAST).isEmpty()) text = withoutLast(text);
        if (!draft.get(Draft.MAX_WORDS).isEmpty()) text = within(text, Integer.parseInt(draft.get(Draft.MAX_WORDS)));
        if (!draft.get(Draft.EMOJI).isEmpty()) text += draft.kind() == DraftKind.WISH ? DraftWords.EMOJI_WISH : DraftWords.EMOJI_OTHER;
        return text.replace(LINE_BREAK, "\n");
    }

    /** Chen câu thêm vào trước câu cuối, vì câu cuối thường là lời cảm ơn. */
    private static String insert(String text, String extra) {
        var sentences = new ArrayList<>(Arrays.asList(SENTENCE.split(text)));
        sentences.add(Math.max(1, sentences.size() - 1), extra);
        return String.join(" ", sentences);
    }

    private static Map<String, String> values(Draft draft) {
        var values = new HashMap<>(draft.details());
        String to = ChatLanguage.fold(draft.get(Draft.TO));
        String name = draft.get(Draft.NAME);
        String call = to.isEmpty() ? DraftWords.DEFAULT_CALL : lookup(DraftWords.CALLS, to, draft.get(Draft.TO));
        values.put(Draft.TO, name.isEmpty() ? call : call.equals(DraftWords.DEFAULT_CALL) ? name : call + " " + name);
        values.putIfAbsent(Draft.ME, lookup(DraftWords.SELF, to, DraftWords.DEFAULT_SELF));
        values.put(Draft.TO + ENGLISH_SUFFIX, !name.isEmpty() ? name
                : Character.isUpperCase(draft.get(Draft.TO).isEmpty() ? 'a' : draft.get(Draft.TO).charAt(0)) ? draft.get(Draft.TO)
                : DraftWords.DEFAULT_CALL_EN);
        values.put(Draft.REASON + ENGLISH_SUFFIX, lookup(DraftWords.REASONS_EN, ChatLanguage.fold(draft.get(Draft.REASON)), ""));
        return values;
    }

    private static String lookup(Map<Pattern, String> words, String said, String otherwise) {
        return words.entrySet().stream().filter(e -> e.getKey().matcher(said).matches()).map(Map.Entry::getValue).findFirst().orElse(otherwise);
    }

    /** Cụm trong [[…]] thiếu thông tin thì bỏ cả cụm; {Me} là {me} viết hoa. */
    private static String fill(String text, Map<String, String> values) {
        String shorter = OPTIONAL.matcher(text).replaceAll(m ->
                Matcher.quoteReplacement(SLOT.matcher(m.group(1)).results().allMatch(s -> !value(values, s.group(1)).isEmpty())
                ? m.group(1) : ""));
        return SLOT.matcher(shorter).replaceAll(m -> Matcher.quoteReplacement(value(values, m.group(1)))).replaceAll(" +", " ").strip();
    }

    private static String value(Map<String, String> values, String slot) {
        boolean capital = Character.isUpperCase(slot.charAt(0));
        String value = values.getOrDefault(Character.toLowerCase(slot.charAt(0)) + slot.substring(1), "");
        return !capital || value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String withoutLast(String text) {
        var sentences = SENTENCE.split(text);
        return sentences.length < 2 ? text : Arrays.stream(sentences).limit(sentences.length - 1L).collect(Collectors.joining(" "));
    }

    /** Bỏ dần câu cuối cho vừa số chữ; một câu vẫn dài thì để nguyên, cắt ngang câu đọc rất cụt. */
    private static String within(String text, int words) {
        String shorter = text;
        while (shorter.split("\\s+").length > words && SENTENCE.split(shorter).length > 1) shorter = withoutLast(shorter);
        return shorter;
    }
}
