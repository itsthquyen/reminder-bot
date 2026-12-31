package vn.botnhacviec.feature.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Nơi muốn nói thêm một câu sau khi người dùng vừa đặt xong một lời nhắc. Chỉ nơi đầu tiên có lời được nói. */
public interface ReminderSavedListener {

    Optional<OutgoingMessage> afterReminder(UserContext context);
}
