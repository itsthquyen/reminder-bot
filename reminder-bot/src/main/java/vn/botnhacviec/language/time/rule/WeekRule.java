package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.regex.MatchResult;

/** "cuối tuần", "cuối tuần sau", "tuần sau". */
public final class WeekRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (!draft.needsDate()) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.WEEKEND, x -> true);
        if (m != null) {
            // Đang Chủ nhật thì "cuối tuần" là hôm nay
            LocalDate weekend = draft.today.getDayOfWeek() == DayOfWeek.SUNDAY ? draft.today
                    : draft.today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            draft.date = m.group(1) != null && !m.group(1).equals("nay") ? weekend.plusWeeks(1) : weekend;
            sentence.use(m);
            return;
        }
        m = sentence.find(VietnameseTimeParserPatterns.NEXT_WEEK, x -> true);
        if (m != null) {
            draft.date = draft.today.plusWeeks(1);
            sentence.use(m);
        }
    }
}
