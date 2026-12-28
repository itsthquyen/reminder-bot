package vn.botnhacviec.reminder.dto;

import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;
import java.util.List;

/** Lời nhắc tới giờ, người nhận và các tài khoản chat của họ. */
public record DueReminder(Reminder reminder, AppUser user, List<ChannelAccount> accounts) {
}
