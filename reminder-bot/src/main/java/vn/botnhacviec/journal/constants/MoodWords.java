package vn.botnhacviec.journal.constants;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Từ chỉ tâm trạng và điểm tương ứng từ 1 tới 10, viết không dấu. */
public final class MoodWords {

    public static final Map<Pattern, Integer> SCORES = new LinkedHashMap<>();
    /** Từ điểm này trở lên coi là ngày vui. */
    public static final int GOOD_FROM = 6;

    static {
        word("tuyet voi|hanh phuc|rat vui|vui lam|vui qua", 9);
        word("vui|thich|phan khoi|tu hao", 8);
        word("binh thuong|on|tam|cung duoc", 6);
        word("met|chan|luoi", 4);
        word("buon|lo|cang thang|stress|co don|that vong", 3);
        word("te|toi te|rat buon|kiet suc|khoc", 2);
    }

    private static void word(String words, int score) {
        SCORES.put(Pattern.compile("^(?:hoi |kha |rat )?(?:" + words + ")(?: qua| lam| ghe)?$"), score);
    }

    private MoodWords() {
    }
}
