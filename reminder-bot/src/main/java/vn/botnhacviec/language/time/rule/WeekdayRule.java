package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;

/** Một thứ trong tuần: "thứ 6", "thứ 6 tuần sau". */
public final class WeekdayRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (!draft.needsDate()) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.WD_TOKEN, x -> WeekdayReader.accentOk(sentence, x.start(), x.end()));
        if (m == null) return;
        DayOfWeek day = WeekdayReader.day(m);
        int end = m.end();
        Matcher week = VietnameseTimeParserPatterns.WD_MODIFIER.matcher(sentence.folded).region(end, sentence.folded.length()).useTransparentBounds(true);
        if (week.lookingAt() && sentence.isFree(end, week.end())) {
            end = week.end();
            draft.date = inWeek(draft.today, day, week.group(1).replaceAll("\\s+", " "));
        } else {
            draft.date = draft.today.with(TemporalAdjusters.nextOrSame(day));
            draft.weekdayImplicit = true;
        }
        sentence.use(m.start(), end);
    }

    private static LocalDate inWeek(LocalDate today, DayOfWeek day, String week) {
        LocalDate thisWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusDays(day.getValue() - 1);
        return switch (week) {
            case "tuan sau", "tuan toi" -> thisWeek.plusWeeks(1);
            case "tuan sau nua" -> thisWeek.plusWeeks(2);
            case "tuan nay", "nay" -> thisWeek;
            default -> null;
        };
    }
}
