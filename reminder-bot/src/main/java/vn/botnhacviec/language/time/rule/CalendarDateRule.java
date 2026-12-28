package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.time.LocalDate;
import java.util.regex.MatchResult;

/** "20/12", "ngày 20 tháng 12". */
public final class CalendarDateRule implements TimeRule {

    private static final int CENTURY = 100;
    private static final int THIS_CENTURY = 2000;
    /** Ngày 29/2 cách nhau xa nhất 8 năm. */
    private static final int YEARS_AHEAD = 8;

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (!draft.needsDate()) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.DATE_TEXT, x -> true);
        if (m == null) {
            m = sentence.find(VietnameseTimeParserPatterns.DATE_SLASH, x -> true);
        }
        if (m == null) return;
        int day = Integer.parseInt(m.group(1));
        int month = Integer.parseInt(m.group(2));
        LocalDate date = m.group(3) == null ? nextTime(draft.today, month, day) : inYear(Integer.parseInt(m.group(3)), month, day);
        if (date == null) {
            draft.reject();
            return;
        }
        draft.date = date;
        sentence.use(m);
    }

    private static LocalDate inYear(int year, int month, int day) {
        return ClockRules.safeDate(year < CENTURY ? year + THIS_CENTURY : year, month, day);
    }

    /** Không nói năm: năm nay nếu chưa qua, không thì năm gần nhất có ngày này. */
    private static LocalDate nextTime(LocalDate today, int month, int day) {
        LocalDate thisYear = ClockRules.safeDate(today.getYear(), month, day);
        boolean leapDay = month == 2 && day == 29;
        if (thisYear == null && !leapDay || thisYear != null && !thisYear.isBefore(today)) return thisYear;
        LocalDate found = null;
        for (int i = 1; i <= YEARS_AHEAD && found == null; i++) found = ClockRules.safeDate(today.getYear() + i, month, day);
        return found;
    }
}
