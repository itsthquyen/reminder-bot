package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.constants.DayPeriod;
import vn.botnhacviec.language.constants.VietnameseTimeParserPatterns;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;

import java.util.regex.MatchResult;

/** Buổi đứng riêng: "chiều thứ 6 3h". Chỉ khi gõ có dấu, để tránh nhầm "sang", "tôi". */
public final class LonePeriodRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.period != null || !sentence.accented || draft.exact != null) return;
        MatchResult m = sentence.find(VietnameseTimeParserPatterns.PERIOD_ALONE, x -> sentence.accentOk(x, 1)
                && !VietnameseTimeParserPatterns.AN_BUA_COM_DO.matcher(sentence.folded.substring(0, x.start(1))).matches());
        if (m == null) return;
        draft.period = DayPeriod.of(m.group(1));
        sentence.use(m);
    }
}
