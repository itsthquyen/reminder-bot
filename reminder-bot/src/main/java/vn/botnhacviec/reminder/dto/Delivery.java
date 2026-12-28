package vn.botnhacviec.reminder.dto;

import vn.botnhacviec.reminder.dto.DeliveryAttempt;
import vn.botnhacviec.reminder.dto.DueReminder;
import vn.botnhacviec.reminder.dto.RepeatDecision;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;
import vn.botnhacviec.user.domain.AppUser;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Một lần gửi lời nhắc, đi qua từng bước của ReminderDeliveryService. */
public final class Delivery {
    public final long reminderId;
    public DueReminder s;
    public Reminder r;
    public AppUser user;
    public ZoneId zone;
    public Instant now;
    public LocalDateTime localNow;
    public Instant nextEvent;
    public Instant nextFire;
    public RepeatDecision repeat;
    public OutgoingMessage msg;
    public List<DeliveryAttempt> attempts;
    public boolean sent;
    public boolean temporary;

    public Delivery(long reminderId) {
        this.reminderId = reminderId;
    }
}
