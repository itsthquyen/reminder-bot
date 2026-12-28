package vn.botnhacviec.language.time;

import vn.botnhacviec.language.constants.TimeParserWords;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Một câu đang đọc: ba bản của chuỗi (gốc, chữ thường, bỏ dấu; cùng độ dài) và các đoạn đã dùng. */
public final class Sentence {
    public final String original;
    public final String lower;
    public final String folded;
    public final boolean accented;
    private final boolean[] used;

    public Sentence(String input) {
        String nfc = TextNormalizer.nfc(input);
        String low = TextNormalizer.lower(nfc);
        if (low.length() != nfc.length()) {
            nfc = low; // hiếm gặp; giữ cho các chuỗi cùng độ dài
        }
        this.original = nfc;
        this.lower = low;
        this.folded = TextNormalizer.fold(low);
        this.accented = !folded.equals(lower);
        this.used = new boolean[folded.length()];
    }

    public MatchResult find(Pattern p, Predicate<MatchResult> accept) {
        Matcher m = p.matcher(folded);
        int from = 0;
        while (from <= folded.length() && m.find(from)) {
            MatchResult r = m.toMatchResult();
            if (r.end() > r.start() && isFree(r.start(), r.end()) && accept.test(r)) {
                return r;
            }
            from = r.start() + 1;
        }
        return null;
    }

    public boolean isFree(int s, int e) {
        for (int i = s; i < e; i++) {
            if (used[i]) {
                return false;
            }
        }
        return true;
    }

    public void use(MatchResult m) {
        use(m.start(), m.end());
    }

    public void use(int s, int e) {
        for (int i = s; i < e; i++) {
            used[i] = true;
        }
    }

    /** Nếu gõ có dấu, từ ở nhóm {@code group} phải đúng dấu (vd "tối" chứ không phải "tôi"). */
    public boolean accentOk(MatchResult m, int group) {
        if (!accented || m.group(group) == null) {
            return true;
        }
        String key = m.group(group);
        List<String> forms = TimeParserWords.ACCENTED.get(key);
        if (forms == null) {
            return true;
        }
        String actual = lower.substring(m.start(group), m.end(group));
        return forms.contains(actual);
    }

    /** Phần còn lại của câu gốc sau khi bỏ các đoạn thời gian và từ thừa. */
    public String content() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < original.length(); i++) {
            sb.append(used[i] ? ' ' : original.charAt(i));
        }
        String text = sb.toString().replaceAll("\\s+", " ").trim();
        String before;
        do {
            before = text;
            text = trimOnce(text);
        } while (!text.isEmpty() && !text.equals(before));
        return text;
    }

    private static String trimOnce(String text) {
        String s = VietnameseTimeParserPatterns.OUTER_PUNCTUATION.matcher(text).replaceAll("");
        String low = TextNormalizer.lower(s);
        for (String filler : TimeParserWords.LEADING_FILLER) {
            if (low.equals(filler) || low.startsWith(filler + " ") || low.startsWith(filler + ",")) {
                s = s.substring(filler.length()).trim();
                break;
            }
        }
        low = TextNormalizer.lower(s);
        for (String filler : TimeParserWords.TRAILING_FILLER) {
            if (low.equals(filler) || low.endsWith(" " + filler)) {
                return s.substring(0, s.length() - filler.length()).trim();
            }
        }
        return s;
    }
}
