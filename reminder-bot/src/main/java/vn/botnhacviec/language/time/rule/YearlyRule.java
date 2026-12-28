package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.time.DateTimeException;
import java.time.MonthDay;
import java.util.regex.MatchResult;

/** "12/8 hằng năm". */
public final class YearlyRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.YEARLY, x -> !sentence.accented
                || VietnameseTimeParserPatterns.HANG_MOI_NAM.matcher(sentence.lower.substring(x.start(), x.end())).matches());
        if (m == null) return;
        sentence.use(m);
        MatchResult day = sentence.find(VietnameseTimeParserPatterns.DATE_SLASH, x -> true);
        if (day == null) day = sentence.find(VietnameseTimeParserPatterns.DATE_TEXT, x -> true);
        if (day == null || day.group(3) != null || draft.interval > 0) {
            draft.reject();
            return;
        }
        try {
            draft.annual = MonthDay.of(Integer.parseInt(day.group(2)), Integer.parseInt(day.group(1)));
        } catch (DateTimeException impossibleDay) {
            draft.reject();
            return;
        }
        sentence.use(day);
    }
}
