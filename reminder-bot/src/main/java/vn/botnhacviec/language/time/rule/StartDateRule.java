package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.time.LocalDate;
import java.util.regex.MatchResult;

/** "bắt đầu từ mai", "từ 20/12". */
public final class StartDateRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.START_ON, x -> true);
        if (m == null) return;
        String[] parts = m.group(1).split("/");
        LocalDate starts = switch (m.group(1)) {
            case "mai" -> draft.today.plusDays(1);
            case "hom nay" -> draft.today;
            case "ngay kia" -> draft.today.plusDays(2);
            default -> ClockRules.safeDate(parts.length == 3 ? Integer.parseInt(parts[2]) : draft.today.getYear(),
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[0]));
        };
        if (starts == null) {
            draft.reject();
            return;
        }
        draft.starts = parts.length == 2 && starts.isBefore(draft.today) ? starts.plusYears(1) : starts;
        sentence.use(m);
    }
}
