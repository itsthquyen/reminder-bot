package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.util.regex.MatchResult;

/** "cứ 2 tiếng". */
public final class IntervalRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.INTERVAL, x -> true);
        if (m == null) return;
        draft.interval = Math.toIntExact(ClockRules.toDuration(Integer.parseInt(m.group(1)), m.group(2)).toMinutes());
        if (draft.interval <= 0 || draft.before != null && draft.before.toMinutes() >= draft.interval) {
            draft.reject();
            return;
        }
        sentence.use(m);
    }
}
