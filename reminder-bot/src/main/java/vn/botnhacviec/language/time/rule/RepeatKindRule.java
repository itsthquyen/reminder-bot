package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;


/** Đã biết là lặp theo khoảng hoặc hằng năm thì chốt kiểu lặp trước khi đọc các kiểu khác. */
public final class RepeatKindRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.interval > 0) draft.freq = Recurrence.Freq.INTERVAL;
        else if (draft.annual != null) draft.freq = Recurrence.Freq.YEARLY;
        if (draft.exact != null && (draft.freq != null || !draft.exact.isAfter(draft.now))) draft.reject();
    }
}
