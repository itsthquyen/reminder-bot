package vn.botnhacviec.phraseguess.utils;

import java.text.Normalizer;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns.*;

/** Cắt câu thành mẩu chữ cho bộ đoán ý. Phải giống hệt features() trong scripts/intent-model/model.mjs. */
public final class TextFeatures {

    private static final int SHORTEST_PIECE = 3;
    private static final int LONGEST_PIECE = 5;
    private static final int LONGEST_COUNTED = 12;

    private TextFeatures() {
    }

    public static String fold(String text) {
        return MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    private static String clean(String text) {
        String lower = NUMBER.matcher(Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)).replaceAll("#");
        return SPACES.matcher(NOT_LETTER.matcher(lower).replaceAll(" ")).replaceAll(" ").strip();
    }

    /** Câu nói tiếp: mẩu chữ của câu, hoàn cảnh, và từng cặp hoàn cảnh với chữ. Phải giống inContext() trong model.mjs. */
    public static Set<Integer> inContext(LinearModel model, String text, Collection<String> state) {
        Set<Integer> out = of(model, text, "");
        String[] p = fold(clean(text)).split(" ");
        var sorted = state.stream().sorted().toList();
        out.add(model.bucket("state " + String.join(",", sorted)));
        for (String s : sorted) {
            out.add(model.bucket("s " + s));
            for (int i = 0; i < p.length; i++) {
                out.add(model.bucket("x " + s + "|" + p[i]));
                if (i > 0) out.add(model.bucket("X " + s + "|" + p[i - 1] + " " + p[i]));
            }
        }
        return out;
    }

    public static Set<Integer> of(LinearModel model, String text, String topic) {
        String clean = clean(text), bare = fold(clean);
        String[] w = clean.split(" "), p = bare.split(" ");
        Set<Integer> out = new LinkedHashSet<>();
        for (int i = 0; i < w.length; i++) {
            out.add(model.bucket("w " + w[i]));
            out.add(model.bucket("p " + p[i]));
            if (i > 0) {
                out.add(model.bucket("W " + w[i - 1] + " " + w[i]));
                out.add(model.bucket("P " + p[i - 1] + " " + p[i]));
            }
            if (i > 1) out.add(model.bucket("3 " + p[i - 2] + " " + p[i - 1] + " " + p[i]));
        }
        out.add(model.bucket("first " + p[0] + " " + (p.length > 1 ? p[1] : "")));
        out.add(model.bucket("last " + p[p.length - 1]));
        out.add(model.bucket("length " + Math.min(LONGEST_COUNTED, p.length >> 1)));
        String padded = " " + bare + " ";
        for (int n = SHORTEST_PIECE; n <= LONGEST_PIECE; n++)
            for (int i = 0; i + n <= padded.length(); i++) out.add(model.bucket("c" + padded.substring(i, i + n)));
        if (!topic.isEmpty()) out.add(model.bucket("topic " + topic));
        return out;
    }
}
