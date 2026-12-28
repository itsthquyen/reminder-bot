package vn.botnhacviec.language.time.rule;

import vn.botnhacviec.language.time.Sentence;
import vn.botnhacviec.language.time.TimeDraft;
import vn.botnhacviec.language.time.TimeRule;


/** Có ngày bắt đầu mà không lặp thì đó chính là ngày của việc. */
public final class StartAsDateRule implements TimeRule {

    @Override
    public void read(Sentence sentence, TimeDraft draft) {
        if (draft.starts != null && draft.freq == null && draft.date == null) draft.date = draft.starts;
    }
}
