package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;

/** "mỗi thứ 2, 4, 6", "thứ 6 hằng tuần", "hằng tuần". */
public final class WeeklyRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.exact != null || draft.freq != null) return;
        WeekdayReader.WeekdayList list = WeekdayReader.list(sentence);
        if (list != null) listedDays(sentence, draft, list);
        if (draft.freq != null) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.WEEKLY_ALONE, x -> sentence.accentOk(x, 1));
        if (m != null) {
            draft.freq = Recurrence.Freq.WEEKLY;
            draft.days.add(draft.today.getDayOfWeek());
            sentence.use(m);
        }
    }

    /** Nhiều thứ, hoặc một thứ kèm "mỗi", "hằng tuần" thì mới là lịch lặp. */
    private static void listedDays(Sentence sentence, TimeDraft draft, WeekdayReader.WeekdayList list) {
        boolean recurring = list.days().size() > 1;
        int start = list.start();
        int end = list.end();
        Matcher prefix = VietnameseTimeParserPatterns.WEEKLY_PREFIX.matcher(sentence.folded).region(0, start)
                .useTransparentBounds(true).useAnchoringBounds(true);
        if (prefix.find() && sentence.isFree(prefix.start(), start) && sentence.accentOk(prefix.toMatchResult(), 1)) {
            recurring = true;
            start = prefix.start();
        }
        Matcher suffix = VietnameseTimeParserPatterns.WEEKLY_SUFFIX.matcher(sentence.folded).region(end, sentence.folded.length()).useTransparentBounds(true);
        if (suffix.lookingAt() && sentence.isFree(end, suffix.end()) && sentence.accentOk(suffix.toMatchResult(), 1)) {
            recurring = true;
            end = suffix.end();
        }
        if (!recurring) return;
        draft.freq = Recurrence.Freq.WEEKLY;
        draft.days.addAll(list.days());
        sentence.use(start, end);
    }
}
