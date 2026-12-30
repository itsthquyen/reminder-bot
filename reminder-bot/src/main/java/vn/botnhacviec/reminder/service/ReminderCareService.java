package vn.botnhacviec.reminder.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderCare;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.Period;
import java.util.List;
import java.util.Optional;

/** Phần thêm của lời nhắc: nút hoãn theo thói quen, lặp từ lúc làm xong, luân phiên, hỏi lại khi bị bỏ qua. */
public interface ReminderCareService {

    Optional<ReminderCare> find(long reminderId);

    void repeatAfterDone(Reminder reminder, Period gap);

    void takeTurns(Reminder reminder, List<String> names);

    /** Thêm nút hoãn, tên người tới lượt và câu hỏi khi lời nhắc lặp bị bỏ qua nhiều lần. */
    OutgoingMessage dress(OutgoingMessage due, Reminder reminder, AppUser user);

    /** Vừa gửi một lần của lời nhắc lặp. */
    void sent(Reminder reminder);

    /** Người dùng vừa bấm một nút. Trả về giờ của lần sau nếu lời nhắc này lặp từ lúc làm xong. */
    Optional<Instant> answered(Reminder reminder, Action action, AppUser user);
}
