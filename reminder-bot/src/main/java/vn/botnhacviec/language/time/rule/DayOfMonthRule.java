package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.regex.MatchResult;

/** "ngày 20" mà không nói tháng. */
public final class DayOfMonthRule implements TimeRule {

    private static final int LONGEST_MONTH = 31;
    private static final int MONTHS_AHEAD = 12;

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (!draft.needsDate()) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.DAY_ONLY, x -> true);
        if (m == null) return;
        int day = Integer.parseInt(m.group(1));
        if (day == 0 || day > LONGEST_MONTH) {
            draft.reject();
            return;
        }
        LocalDate date = next(draft.today, day);
        if (date == null) return;
        draft.date = date;
        sentence.use(m);
    }

    /** Tháng gần nhất có ngày này mà chưa qua. */
    private static LocalDate next(LocalDate today, int day) {
        for (int i = 0; i < MONTHS_AHEAD; i++) {
            YearMonth month = YearMonth.from(today).plusMonths(i);
            if (day <= month.lengthOfMonth() && !month.atDay(day).isBefore(today)) return month.atDay(day);
        }
        return null;
    }
}
