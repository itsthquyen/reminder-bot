package vn.botnhacviec.reminder.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.reminder.constants.ReminderReplyMessages;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderCare;
import vn.botnhacviec.reminder.repository.ReminderCareRepository;
import vn.botnhacviec.reminder.service.ReminderCareService;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.reminder.utils.CallbackData;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.reminder.constants.ReminderCareConstants.*;

@Service
public class ReminderCareServiceImpl implements ReminderCareService {

    private final ReminderCareRepository repository;
    private final TimeProvider time;

    public ReminderCareServiceImpl(ReminderCareRepository repository, TimeProvider time) {
        this.repository = repository;
        this.time = time;
    }

    @Override
    public Optional<ReminderCare> find(long reminderId) {
        return repository.find(reminderId);
    }

    private ReminderCare care(Reminder r) {
        return repository.find(r.getId()).orElseGet(() -> ReminderCare.empty(r.getId(), r.getUserId()));
    }

    @Override
    public void repeatAfterDone(Reminder r, Period gap) {
        repository.save(new ReminderCare(r.getId(), r.getUserId(), gap, List.of(), 0, 0));
    }

    @Override
    public void takeTurns(Reminder r, List<String> names) {
        repository.save(new ReminderCare(r.getId(), r.getUserId(), null, List.copyOf(names), 0, 0));
    }

    @Override
    public OutgoingMessage dress(OutgoingMessage due, Reminder r, AppUser user) {
        var care = care(r);
        var now = time.nowIn(user.zone());
        List<List<Button>> rows = new ArrayList<>(ReminderReplies.dueButtons(r.getId(), now, repository.findSnoozes(user.getId())));
        String text = due.text();
        if (care.current() != null) text += ReminderReplyMessages.TURN.formatted(care.current());
        if (r.isRecurring() && ASK_AFTER.contains(care.ignored())) {
            text += ReminderReplyMessages.IGNORED.formatted(care.ignored());
            rows.add(List.of(new Button(ReminderReplyMessages.CHANGE_TIME, "item:reminder:edit:" + r.getId()),
                    new Button(ReminderReplyMessages.STOP, CallbackData.encode(Action.CANCEL, r.getId())),
                    new Button(ReminderReplyMessages.KEEP, CallbackData.encode(Action.KEEP, r.getId()))));
        }
        return new OutgoingMessage(text, rows).withMoments(due.moments());
    }

    @Override
    public void sent(Reminder r) {
        if (!r.isRecurring()) return;
        var care = care(r);
        if (care.ignored() != NEVER_ASK) repository.save(care.withIgnored(care.ignored() + 1));
    }

    @Override
    public Optional<Instant> answered(Reminder r, Action action, AppUser user) {
        if (action.snooze()) repository.addSnooze(user.getId(), action.name());
        var found = repository.find(r.getId());
        if (found.isEmpty()) return Optional.empty();
        ReminderCare care = found.get();
        int ignored = action == Action.KEEP || care.ignored() == NEVER_ASK ? NEVER_ASK : 0;
        repository.save((action == Action.DONE ? care.nextTurn() : care).withIgnored(ignored));
        if (action != Action.DONE || care.afterDone() == null) return Optional.empty();
        // Bấm Xong lần nữa trên tin cũ: lần sau đã được đặt rồi, không dời thêm
        if (r.getStatus() == Reminder.Status.PENDING && r.getEventAt().isAfter(time.now())) return Optional.of(r.getEventAt());
        LocalDateTime at = LocalDateTime.ofInstant(r.getEventAt(), user.zone());
        return Optional.of(time.nowIn(user.zone()).toLocalDate().plus(care.afterDone()).atTime(at.toLocalTime()).atZone(user.zone()).toInstant());
    }
}
