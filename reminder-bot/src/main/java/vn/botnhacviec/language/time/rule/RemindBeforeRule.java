package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.util.regex.MatchResult;

/** "nhắc trước 1 ngày". */
public final class RemindBeforeRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.REMIND_BEFORE_1, x -> true);
        if (m == null) {
            m = sentence.find(VietnameseTimeParserPatterns.REMIND_BEFORE_2, x -> true);
        }
        if (m == null) return;
        draft.before = ClockRules.toDuration(Integer.parseInt(m.group(1)), m.group(2));
        sentence.use(m);
    }
}
