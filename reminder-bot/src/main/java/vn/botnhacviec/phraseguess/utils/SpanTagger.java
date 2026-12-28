package vn.botnhacviec.phraseguess.utils;

import vn.botnhacviec.phraseguess.constants.SpanKind;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns.*;

/** Xem từng chữ thuộc việc gì, ai, lúc nào… Phải giống hệt scripts/intent-model/spans.mjs. */
public final class SpanTagger {

    private static final String EDGE = "_";

    private final LinearModel model;

    public SpanTagger(LinearModel model) {
        this.model = model;
    }

    private record Token(String word, boolean stop) {
    }

    /** Một đoạn liền nhau cùng loại. */
    public record Span(SpanKind kind, String text) {
    }

    private static List<Token> tokens(String text) {
        var list = new ArrayList<Token>();
        for (String raw : SPACES.split(Normalizer.normalize(text, Normalizer.Form.NFC).strip())) {
            String word = OUTER_PUNCTUATION.matcher(raw).replaceAll("");
            if (!word.isEmpty()) list.add(new Token(word, STOP_AFTER.matcher(raw).matches()));
        }
        return list;
    }

    public List<Span> spans(String text, String intent) {
        var list = tokens(text);
        var spans = new ArrayList<Span>();
        String before = EDGE;
        boolean stopped = false;
        for (int i = 0; i < list.size(); i++) {
            String label = model.rank(features(list, i, intent, before)).getFirst().key();
            if (!label.equals(SpanKind.NOTHING)) {
                if (label.equals(before)) {
                    var last = spans.removeLast();
                    spans.add(new Span(last.kind(), last.text() + (stopped ? ", " : " ") + list.get(i).word()));
                } else spans.add(new Span(SpanKind.valueOf(label), list.get(i).word()));
            }
            before = label;
            stopped = list.get(i).stop();
        }
        return spans;
    }

    private static String shape(List<Token> list, int i) {
        return i < 0 || i >= list.size() ? EDGE : DIGITS.matcher(TextFeatures.fold(list.get(i).word())).replaceAll("#");
    }

    private static String capital(List<Token> list, int i) {
        return i > 0 && i < list.size() && Character.isUpperCase(list.get(i).word().codePointAt(0)) ? "Y" : "n";
    }

    private Set<Integer> features(List<Token> list, int i, String intent, String before) {
        String a = shape(list, i - 2), b = shape(list, i - 1), c = shape(list, i), d = shape(list, i + 1), e = shape(list, i + 2);
        String cut = (i > 0 && list.get(i - 1).stop() ? "P" : "") + (list.get(i).stop() ? "N" : ""), capital = capital(list, i);
        var out = new LinkedHashSet<Integer>();
        for (String feature : List.of("capital " + capital + capital(list, i + 1), "capital-1 " + capital + " " + b, "capital before "
                + capital + " " + before, "capital intent " + capital + " " + intent,
                "0 " + c, "0w " + list.get(i).word().toLowerCase(Locale.ROOT), "-1 " + b, "-2 " + a, "1 " + d, "2 " + e, "-10 " + b + " "
                        + c, "01 " + c + " " + d, "-11 " + b + " " + d, "-2-1 " + a + " " + b, "12 " + d + " " + e,
                "cut " + cut, "cut before " + cut + " " + before, "intent " + intent, "intent-1 " + intent + " " + b, "intent0 " + intent
                        + " " + c, "intent1 " + intent + " " + d,
                "before " + before, "before0 " + before + " " + c, "before-1 " + before + " " + b, "beforei " + before + " "
                        + intent)) out.add(model.bucket(feature));
        return out;
    }
}
