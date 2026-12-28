package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PointedReminder;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import java.util.List;

/** Tìm lịch mà câu chỉ tới bằng thứ tự, giờ hoặc buổi. */
public interface ReminderPointingService {

    PointedReminder refer(AppUser user, RecentItem recent, List<Reminder> items, String s);
}
