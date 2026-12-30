package vn.botnhacviec.nag.service.impl;

import vn.botnhacviec.reminder.service.ReminderAlone;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.nag.constants.NagConstants;
import vn.botnhacviec.nag.constants.NagMessages;
import vn.botnhacviec.nag.dto.Nag;
import vn.botnhacviec.nag.dto.NagSetting;
import vn.botnhacviec.nag.repository.NagRepository;
import vn.botnhacviec.nag.service.NagService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderAnswered;
import vn.botnhacviec.reminder.dto.ReminderSent;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class NagServiceImpl implements NagService, ReminderAlone {

    private static final LocalTime NIGHT_FROM = LocalTime.of(22, 0);
    private static final LocalTime NIGHT_TO = LocalTime.of(6, 0);

    private final NagRepository repository;
    private final ReminderRepository reminders;
    private final AppUserRepository users;
    private final UserNotificationService notifications;
    private final TimeProvider time;

    public NagServiceImpl(NagRepository repository, ReminderRepository reminders, AppUserRepository users,
                          UserNotificationService notifications, TimeProvider time) {
        this.repository = repository;
        this.reminders = reminders;
        this.users = users;
        this.notifications = notifications;
        this.time = time;
    }

    @Override
    public Nag enable(long userId, long reminderId, Integer everyMinutes, Integer maxTimes) {
        var old = repository.find(reminderId);
        int every = everyMinutes != null ? Math.clamp(everyMinutes, NagConstants.MIN_MINUTES, NagConstants.MAX_MINUTES)
                : old.map(Nag::everyMinutes).orElseGet(() -> setting(userId).everyMinutes());
        int max = maxTimes != null ? Math.max(1, maxTimes) : old.map(Nag::maxTimes).orElse(NagConstants.MAX_TIMES);
        Long next = old.filter(Nag::ringing).map(n -> later(every)).orElse(null);
        var nag = new Nag(reminderId, userId, every, max, old.map(Nag::sentCount).orElse(0), next);
        repository.save(nag);
        return nag;
    }

    @Override
    public void disable(long reminderId) {
        repository.delete(reminderId);
    }

    /** Nhắc dai phải có tin riêng thì các lần nhắc lại mới rõ là việc nào. */
    @Override
    public boolean alone(long userId, long reminderId) {
        return repository.find(reminderId).isPresent() || setting(userId).enabled();
    }

    @Override
    public List<Nag> all(long userId) {
        return repository.findByUser(userId);
    }

    @Override
    public Optional<Nag> ringing(long userId) {
        return repository.findByUser(userId).stream().filter(Nag::ringing).max(Comparator.comparing(Nag::nextAt));
    }

    @Override
    public void stopRinging(long reminderId) {
        repository.updateNext(reminderId, 0, null);
    }

    @Override
    public void snooze(long reminderId, int minutes) {
        repository.find(reminderId).ifPresent(n -> repository.updateNext(reminderId, n.sentCount(), later(minutes)));
    }

    @Override
    public NagSetting setting(long userId) {
        return repository.findSetting(userId).orElse(new NagSetting(false, NagConstants.EVERY_MINUTES, true));
    }

    @Override
    public void saveSetting(long userId, NagSetting setting) {
        repository.saveSetting(userId, setting);
    }

    /** Lời nhắc vừa gửi: bắt đầu đếm giờ nhắc lại. */
    @EventListener
    public void onSent(ReminderSent sent) {
        var nag = repository.find(sent.reminderId()).or(() -> reminders.findById(sent.reminderId())
                .filter(r -> setting(r.getUserId()).enabled()).map(r -> enable(r.getUserId(), r.getId(), null, null)));
        nag.ifPresent(n -> repository.updateNext(n.reminderId(), 0, later(n.everyMinutes())));
    }

    /** Người dùng đã bấm xong, hoãn hoặc hủy: thôi nhắc lần này. */
    @EventListener
    public void onAnswered(ReminderAnswered answered) {
        repository.find(answered.reminderId()).ifPresent(n -> stopRinging(n.reminderId()));
    }

    @Override
    public int sendDue() {
        int sent = 0;
        for (var nag : repository.findDue(time.now().getEpochSecond(), NagConstants.BATCH_SIZE)) if (sendOne(nag)) sent++;
        return sent;
    }

    private boolean sendOne(Nag nag) {
        var reminder = reminders.findById(nag.reminderId()).filter(r -> r.getStatus() != Reminder.Status.CANCELLED && r.getStatus() != Reminder.Status.DONE);
        var user = users.findById(nag.userId());
        if (reminder.isEmpty() || user.isEmpty()) {
            stopRinging(nag.reminderId());
            return false;
        }
        Long wakeUp = quietUntil(user.get());
        if (wakeUp != null) {
            repository.advance(nag, nag.sentCount(), wakeUp);
            return false;
        }
        int count = nag.sentCount() + 1;
        boolean last = count > nag.maxTimes();
        if (!repository.advance(nag, last ? 0 : count, last ? null : later(nag.everyMinutes()))) return false;
        String content = reminder.get().getContent();
        return notifications.send(user.get().getId(), last ? OutgoingMessage.of(NagMessages.GAVE_UP.formatted(content, nag.maxTimes()))
                : new OutgoingMessage(NagMessages.AGAIN.formatted(count, content), ReminderReplies.dueButtons(nag.reminderId())));
    }

    /** Giây kết thúc giờ yên lặng, hoặc null nếu bây giờ nhắc được. */
    private Long quietUntil(AppUser user) {
        var now = time.nowIn(user.zone());
        LocalTime clock = now.toLocalTime();
        boolean night = setting(user.getId()).quietNight() && (!clock.isBefore(NIGHT_FROM) || clock.isBefore(NIGHT_TO));
        if (!night && !user.isQuiet(clock)) return null;
        LocalTime end = night ? NIGHT_TO : user.getQuietTo();
        var until = now.toLocalDate().atTime(end);
        return (until.isAfter(now) ? until : until.plusDays(1)).atZone(user.zone()).toEpochSecond();
    }

    private long later(int minutes) {
        return time.now().plus(Duration.ofMinutes(minutes)).getEpochSecond();
    }
}
