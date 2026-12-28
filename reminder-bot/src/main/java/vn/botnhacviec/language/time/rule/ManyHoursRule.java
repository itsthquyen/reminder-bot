package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;
import vn.botnhacviec.language.utils.ClockRules;

import java.time.LocalTime;
import java.util.regex.MatchResult;

/** Nhiều giờ trong một ngày: "mỗi ngày 8h và 20h". */
public final class ManyHoursRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.SLOT_LIST, x -> true);
        if (m == null) return;
        if (draft.freq != Recurrence.Freq.DAILY || draft.period != null) {
            draft.reject();
            return;
        }
        var items = VietnameseTimeParserPatterns.SLOT_ITEM.matcher(m.group());
        while (items.find()) {
            String minutes = items.group(2) == null ? "0" : items.group(2);
            if (!ClockRules.validHm(items.group(1), minutes)) {
                draft.reject();
                return;
            }
            DayPeriod period = items.group(3) == null ? null : DayPeriod.of(items.group(3));
            draft.slots.add(LocalTime.of(ClockRules.adjust(Integer.parseInt(items.group(1)), period)[0], Integer.parseInt(minutes)));
        }
        sentence.use(m);
    }
}
