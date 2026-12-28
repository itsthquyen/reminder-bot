package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Sửa một lời nhắc rồi trả lời: đổi giờ, chu kỳ, nội dung, tách một thứ ra giờ khác. */
public interface ReminderChangeService {

    /** Phần nào null thì giữ nguyên. */
    PhraseStep changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content);

    /** Tách một thứ trong tuần ra giờ khác, các thứ còn lại giữ nguyên. */
    PhraseStep split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock);

    /** Dời sang giờ, ngày vừa nói; chỉ nói giờ thì giữ ngày. */
    PhraseStep moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now);
}
