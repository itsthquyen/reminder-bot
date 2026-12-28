package vn.botnhacviec.phraseguess.utils;

import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.phraseguess.constants.PhraseIntent;
import vn.botnhacviec.phraseguess.constants.SpanKind;
import vn.botnhacviec.phraseguess.utils.SpanTagger.Span;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;
import static vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns.*;

/** Viết lại câu vòng vo thành câu lệnh chuẩn mà bot chắc chắn hiểu. */
public final class CommandWriter {

    private static final String LINK_PLACE = "LINK";
    private static final String LIST_PLACE = "LIST";
    private static final String LISTS = "list.";

    private CommandWriter() {
    }

    /** Rỗng khi câu thiếu một chi tiết bắt buộc. */
    public static Optional<String> write(PhraseIntent intent, String text, List<Span> spans) {
        if (intent.command().isEmpty()) return Optional.empty();
        var place = PLACE.matcher(intent.command());
        var out = new StringBuilder();
        while (place.find()) {
            var value = value(place.group(1), text, intent.key().startsWith(LISTS) ? withoutBuying(spans) : spans);
            if (value.isEmpty() && place.group(2) == null) return Optional.empty();
            place.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(value.orElseGet(() -> place.group(2).substring(1))));
        }
        place.appendTail(out);
        return Optional.of(SPACES.matcher(out).replaceAll(" ").strip());
    }

    private static List<Span> withoutBuying(List<Span> spans) {
        return spans.stream().map(s -> s.kind() == SpanKind.WHAT ? new Span(s.kind(), BUYING.matcher(s.text()).replaceFirst("")) : s).toList();
    }

    private static Optional<String> value(String place, String text, List<Span> spans) {
        if (place.equals(LINK_PLACE)) {
            var link = LINK.matcher(text);
            return link.find() ? Optional.of(link.group()) : Optional.empty();
        }
        if (place.equals(LIST_PLACE)) return list(spans);
        var kind = SpanKind.valueOf(place);
        var found = spans.stream().filter(s -> s.kind() == kind).map(Span::text).toList();
        return switch (kind) {
            case WHEN -> found.isEmpty() ? Optional.empty() : Optional.of(time(String.join(" ", found)));
            case MONEY -> amount(found.isEmpty() ? text : found.getFirst());
            case AMOUNT -> found.stream().findFirst();
            // Việc gì thì lấy đoạn dài nhất, vì đoạn lẻ thường là chữ nhặt nhầm
            case WHAT -> found.stream().map(CommandWriter::trim).filter(s -> !s.isEmpty()).max(Comparator.comparingInt(String::length));
            case WHO, WHERE -> found.stream().map(CommandWriter::trim).filter(s -> !s.isEmpty()).findFirst();
        };
    }

    private static Optional<String> amount(String text) {
        OptionalLong value = MoneyWordsReader.first(text);
        return value.isEmpty() ? Optional.empty() : Optional.of(money(value.getAsLong()));
    }

    /** Một chi tiết đã bỏ từ đệm, ngày giờ vùng miền đổi về dạng chung. */
    public static String clean(Span span) {
        return span.kind() == SpanKind.WHEN ? time(span.text()) : trim(span.text());
    }

    private static String trim(String text) {
        String trimmed = LOOSE_ENDS.matcher(text).replaceAll("").strip();
        return PRONOUN.matcher(trimmed).matches() ? "" : trimmed;
    }

    private static String time(String text) {
        String t = text;
        for (var word : TIME_WORDS) t = word.said().matcher(t).replaceAll(word.standard());
        return t;
    }

    /** “ăn sáng 30k, cà phê 25k”: mỗi món phải có đúng một số tiền. */
    private static Optional<String> list(List<Span> spans) {
        var what = spans.stream().filter(s -> s.kind() == SpanKind.WHAT).map(s -> trim(s.text())).toList();
        var cost = new ArrayList<String>();
        for (var span : spans) if (span.kind() == SpanKind.MONEY) amount(span.text()).ifPresent(cost::add);
        if (what.size() < 2 || what.size() != cost.size()) return Optional.empty();
        return Optional.of(java.util.stream.IntStream.range(0, what.size()).mapToObj(i -> what.get(i) + " " + cost.get(i)).collect(Collectors.joining(", ")));
    }
}
