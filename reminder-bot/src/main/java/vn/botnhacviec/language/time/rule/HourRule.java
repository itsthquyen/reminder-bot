package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;

/** Giờ của việc: "9h kém 15", "8 rưỡi", "14:30", "8h", "lúc 8". */
public final class HourRule implements TimeRule {

    private static final int HALF_HOUR = 30;
    private static final int MINUTES_PER_HOUR = 60;
    private static final int HOURS_PER_DAY = 24;

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.exact != null) return;
        MatchResult m = hour(sentence, draft);
        if (m == null) return;
        sentence.use(m);
        DayPeriod beside = periodBeside(sentence, m.start(), m.end());
        if (draft.period == null) draft.period = beside;
    }

    /** Thử từng cách viết giờ, cách nào rõ hơn đứng trước. */
    private static MatchResult hour(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.TIME_KEM, x -> ClockRules.validHm(x.group(1), x.group(2)));
        if (m != null) {
            int less = Integer.parseInt(m.group(2));
            int hour = Integer.parseInt(m.group(1));
            if (less == 0) set(draft, hour, 0);
            else set(draft, (hour + HOURS_PER_DAY - 1) % HOURS_PER_DAY, MINUTES_PER_HOUR - less);
            return m;
        }
        m = sentence.find(VietnameseTimeParserPatterns.TIME_RUOI, x -> ClockRules.validHm(x.group(1), "0"));
        if (m != null) {
            set(draft, Integer.parseInt(m.group(1)), HALF_HOUR);
            return m;
        }
        m = sentence.find(VietnameseTimeParserPatterns.TIME_COLON, x -> ClockRules.validHm(x.group(1), x.group(2)));
        if (m == null) m = sentence.find(VietnameseTimeParserPatterns.TIME_HM, x -> ClockRules.validHm(x.group(1), x.group(2) == null ? "0" : x.group(2)));
        if (m != null) {
            set(draft, Integer.parseInt(m.group(1)), m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
            return m;
        }
        m = sentence.find(VietnameseTimeParserPatterns.TIME_LUC, x -> ClockRules.validHm(x.group(1), "0"));
        if (m != null) set(draft, Integer.parseInt(m.group(1)), 0);
        return m;
    }

    private static void set(TimeDraft draft, int hour, int minute) {
        draft.hour = hour;
        draft.minute = minute;
    }

    /** Buổi đứng sát giờ: "8h tối", "tối 8h". */
    private static DayPeriod periodBeside(Sentence sentence, int start, int end) {
        Matcher after = VietnameseTimeParserPatterns.PERIOD_AFTER.matcher(sentence.folded).region(end, sentence.folded.length()).useTransparentBounds(true);
        if (after.lookingAt() && sentence.isFree(end, after.end()) && sentence.accentOk(after.toMatchResult(), 1)) {
            sentence.use(end, after.end());
            return DayPeriod.of(after.group(1));
        }
        Matcher before = VietnameseTimeParserPatterns.PERIOD_BEFORE.matcher(sentence.folded).region(0, start).useTransparentBounds(true)
                .useAnchoringBounds(true);
        if (!before.find() || !sentence.isFree(before.start(), start) || !sentence.accentOk(before.toMatchResult(), 1)) return null;
        // "ăn tối 8h": chữ "tối" vẫn thuộc nội dung việc
        if (!VietnameseTimeParserPatterns.AN_BUA_COM_DO.matcher(sentence.folded.substring(0, before.start(1))).matches()) sentence.use(before.start(), start);
        return DayPeriod.of(before.group(1));
    }
}
