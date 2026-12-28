package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;

/** "30 phút nữa", "sau 3 ngày", "1 tiếng 15 phút nữa". */
public final class RelativeTimeRule implements TimeRule {

    private static final int HALF_HOUR = 30;
    private static final int MINUTES_PER_HOUR = 60;

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.REL_COMBINED, x -> x.group(1) != null ? saysAfter(sentence, x) : x.group(4) != null);
        if (m != null) {
            hoursAndMinutes(sentence, draft, m);
            return;
        }
        m = sentence.find(VietnameseTimeParserPatterns.REL_HALF, x -> true);
        if (m != null) {
            draft.exact = draft.now.plusMinutes(HALF_HOUR);
            sentence.use(m);
            return;
        }
        m = sentence.find(VietnameseTimeParserPatterns.REL_SAU, x -> saysAfter(sentence, x));
        if (m == null) {
            m = sentence.find(VietnameseTimeParserPatterns.REL_NUA, x -> true);
        }
        if (m != null) {
            oneUnit(draft, Integer.parseInt(m.group(1)), m.group(2), m.group(3) != null);
            sentence.use(m);
        }
    }

    private static void hoursAndMinutes(Sentence sentence, TimeDraft draft, MatchResult m) {
        int minutes = Integer.parseInt(m.group(3));
        if (minutes >= MINUTES_PER_HOUR) {
            draft.reject();
            return;
        }
        draft.exact = draft.now.plusHours(Integer.parseInt(m.group(2))).plusMinutes(minutes);
        sentence.use(m);
    }

    private static void oneUnit(TimeDraft draft, int n, String unit, boolean half) {
        switch (unit) {
            case "phut", "p" -> draft.exact = draft.now.plusMinutes(n);
            case "tieng", "gio", "h" -> draft.exact = draft.now.plusHours(n).plusMinutes(half ? HALF_HOUR : 0);
            case "ngay" -> draft.date = draft.today.plusDays(n);
            case "tuan" -> draft.date = draft.today.plusWeeks(n);
            case "thang" -> draft.date = draft.today.plusMonths(n);
            default -> { }
        }
    }

    /** Chữ "sau" ở đây là "sau 3 ngày", không phải "tuần sau". */
    private static boolean saysAfter(Sentence sentence, MatchResult m) {
        return sentence.lower.startsWith("sau", m.start())
                && !VietnameseTimeParserPatterns.TUAN_THU_THANG_NAM.matcher(sentence.lower.substring(0, m.start())).matches();
    }
}
