package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;

/** "mỗi ngày", "mỗi sáng". */
public final class DailyRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.exact != null || draft.freq != null) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.DAILY, x -> sentence.accentOk(x, 1) && sentence.accentOk(x, 2) && sentence.accentOk(x, 3));
        if (m == null) return;
        draft.freq = Recurrence.Freq.DAILY;
        if (m.group(3) != null) {
            draft.period = DayPeriod.of(m.group(3));
        }
        sentence.use(m);
    }
}
