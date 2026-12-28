package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;

/** "ngày 5 hàng tháng", "mỗi tháng". */
public final class MonthlyRule implements TimeRule {

    private static final int LONGEST_MONTH = 31;

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.exact != null || draft.freq != null) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.MONTHLY_1, x -> sentence.accentOk(x, 2));
        if (m != null) {
            onDay(sentence, draft, m, m.group(1));
            return;
        }
        m = sentence.find(VietnameseTimeParserPatterns.MONTHLY_2, x -> sentence.accentOk(x, 1));
        if (m != null) {
            onDay(sentence, draft, m, m.group(2));
            return;
        }
        m = sentence.find(VietnameseTimeParserPatterns.MONTHLY_3, x -> sentence.accentOk(x, 1));
        if (m != null) onDay(sentence, draft, m, String.valueOf(draft.today.getDayOfMonth()));
    }

    private static void onDay(Sentence sentence, TimeDraft draft, MatchResult m, String day) {
        draft.monthDay = Integer.parseInt(day);
        if (draft.monthDay < 1 || draft.monthDay > LONGEST_MONTH) {
            draft.reject();
            return;
        }
        draft.freq = Recurrence.Freq.MONTHLY;
        sentence.use(m);
    }
}
