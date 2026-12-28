package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.dto.UserContext;
import java.time.LocalDateTime;

/** Đổi các thứ trong tuần của một lịch lặp: "nghỉ thứ 7", "riêng thứ 6 thì 6 giờ". */
public interface WeekdayRuleResolver {

    /** Null nếu câu không nói về thứ trong tuần. */
    PhraseStep weekdays(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now);
}
