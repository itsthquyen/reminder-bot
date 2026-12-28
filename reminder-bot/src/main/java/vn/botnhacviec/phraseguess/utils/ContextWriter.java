package vn.botnhacviec.phraseguess.utils;

import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.phraseguess.constants.ContextAct;
import vn.botnhacviec.phraseguess.constants.SpanKind;
import vn.botnhacviec.phraseguess.utils.SpanTagger.Span;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns.*;

/** Viết câu nói tiếp dài dòng thành câu gọn. */
public final class ContextWriter {

    private static final String REF = "REF";
    private static final String REF_PLACE = "{REF}";
    private static final String TOPIC = "TOPIC";

    private ContextWriter() {
    }

    /** @param pointed câu gọn chỉ đích danh một mục, nên phần lõi có thể sửa luôn mà không hỏi */
    public record Written(String command, boolean pointed) {
    }

    /** Rỗng khi câu thiếu chi tiết cho mọi cách viết. */
    public static Optional<Written> write(ContextAct act, String text, List<Span> spans, String topic) {
        // Chỉ vào mục nói trước thì không được dùng câu gọn nói về mục mới nhất
        boolean first = act.commands()[0].contains(REF_PLACE) && FIRST_ONE.matcher(text).find();
        for (String command : act.commands()) {
            if (command.contains(REF_PLACE) != first) continue;
            if (command.contains(SpanKind.MONEY.name()) && !wholeAmount(text, spans)) continue;
            var written = fill(command, spans, topic);
            if (written.isPresent()) return Optional.of(new Written(written.get(), first || command.contains(SpanKind.WHAT.name())));
        }
        return Optional.empty();
    }

    /** “5 triệu 500” mà chỉ nhặt được “5 triệu” thì sửa sai số tiền, thà không sửa. */
    private static boolean wholeAmount(String text, List<Span> spans) {
        var said = MoneyWordsReader.first(text);
        return said.isPresent() && spans.stream().filter(s -> s.kind() == SpanKind.MONEY).findFirst()
                .map(s -> said.equals(MoneyWordsReader.first(s.text()))).orElse(false);
    }

    private static Optional<String> fill(String command, List<Span> spans, String topic) {
        var place = PLACE.matcher(command);
        var out = new StringBuilder();
        while (place.find()) {
            var value = value(place.group(1), spans, topic);
            if (value.isEmpty()) return Optional.empty();
            place.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        place.appendTail(out);
        return Optional.of(SPACES.matcher(out).replaceAll(" ").strip());
    }

    private static String value(String place, List<Span> spans, String topic) {
        if (place.equals(TOPIC)) return topic;
        if (place.equals(REF)) return " ";
        var kind = SpanKind.valueOf(place);
        var found = spans.stream().filter(s -> s.kind() == kind).map(CommandWriter::clean)
                .filter(s -> !s.isEmpty() && !(kind == SpanKind.WHAT && NOT_A_NAME.matcher(s).matches())
                && !(kind == SpanKind.WHEN && AMOUNT_OF_MONEY.matcher(s).matches())
                && !(kind == SpanKind.MONEY && BARE_NUMBER.matcher(s).matches())).toList();
        if (found.isEmpty()) return "";
        // “9h sáng … thứ 7”: hai đoạn thời gian đứng rời nhau vẫn là một thời điểm
        return kind == SpanKind.WHEN ? String.join(" ", found) : found.getFirst();
    }
}
