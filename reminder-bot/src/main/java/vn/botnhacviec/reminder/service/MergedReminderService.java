package vn.botnhacviec.reminder.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;
import java.util.Optional;

/** Nhiều lời nhắc tới cùng lúc nằm chung một tin, mỗi việc một nút Xong. */
public interface MergedReminderService {

    OutgoingMessage compose(List<Reminder> due, AppUser user);

    boolean owns(String data);

    /** Bấm nút của một việc trong tin gộp: làm việc đó, các việc còn lại vẫn giữ nút. Rỗng khi nút không còn dùng được. */
    Optional<OutgoingMessage> press(AppUser user, String data, String shownText);
}
