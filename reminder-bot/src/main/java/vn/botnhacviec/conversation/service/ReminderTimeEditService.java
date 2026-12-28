package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;
import java.time.Instant;
import java.util.Optional;

/** Dời giờ, ngày của lịch vừa xem. */
public interface ReminderTimeEditService {

    Optional<OutgoingMessage> changeTime(AppUser user, Long account, long id, String value,Instant shown);
}
