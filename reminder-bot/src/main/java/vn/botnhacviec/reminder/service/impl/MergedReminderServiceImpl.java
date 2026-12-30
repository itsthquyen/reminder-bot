package vn.botnhacviec.reminder.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.reminder.constants.ReminderReplyMessages;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.MergedReminderService;
import vn.botnhacviec.reminder.service.ReminderCareService;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.Action;
import vn.botnhacviec.reminder.service.ReminderService.ActionOutcome;
import vn.botnhacviec.reminder.utils.CallbackData;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static vn.botnhacviec.reminder.constants.ReminderCareConstants.MERGED;

@Service
public class MergedReminderServiceImpl implements MergedReminderService {

    private final ReminderService reminders;
    private final ReminderCareService care;
    private final TimeProvider time;

    public MergedReminderServiceImpl(ReminderService reminders, ReminderCareService care, TimeProvider time) {
        this.reminders = reminders;
        this.care = care;
        this.time = time;
    }

    @Override
    public OutgoingMessage compose(List<Reminder> due, AppUser user) {
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        var text = new StringBuilder(ReminderReplyMessages.MERGED_TITLE.formatted(due.size()));
        List<OutgoingMessage.Moment> moments = new ArrayList<>();
        for (Reminder r : due) {
            String when = VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), user.zone()), today);
            String who = care.find(r.getId()).map(c -> c.current()).orElse(null);
            text.append(ReminderReplyMessages.MERGED_LINE.formatted(r.getContent(), when)).append(who == null ? "" : " · 👤 " + who);
            moments.add(new OutgoingMessage.Moment(when, r.getEventAt()));
        }
        return new OutgoingMessage(text.toString(), rows(due)).withMoments(moments);
    }

    /** Dữ liệu nút: m:việc:mã:các mã đang hiện. */
    private static List<List<Button>> rows(List<Reminder> shown) {
        String ids = shown.stream().map(r -> r.getId().toString()).collect(Collectors.joining(","));
        return shown.stream().map(r -> List.of(
                new Button(ReminderReplyMessages.MERGED_DONE.formatted(brief(r.getContent())),
                        MERGED + CallbackData.encode(Action.DONE, r.getId()) + ":" + ids),
                new Button(ReminderReplyMessages.SNOOZE_15, MERGED + CallbackData.encode(Action.SNOOZE_15, r.getId()) + ":" + ids))).toList();
    }

    private static String brief(String content) {
        return content.length() <= ReminderReplyMessages.BUTTON_LENGTH ? content : content.substring(0, ReminderReplyMessages.BUTTON_LENGTH - 1) + "…";
    }

    @Override
    public boolean owns(String data) {
        return data != null && data.startsWith(MERGED);
    }

    @Override
    public Optional<OutgoingMessage> press(AppUser user, String data, String shownText) {
        String body = data.substring(MERGED.length());
        int split = body.lastIndexOf(':');
        var asked = split < 0 ? Optional.<CallbackData.Parsed>empty() : CallbackData.decode(body.substring(0, split));
        if (asked.isEmpty()) return Optional.empty();
        long id = asked.get().reminderId();
        if (!(reminders.act(user, id, asked.get().action()) instanceof ActionOutcome.Ok ok)) return Optional.empty();
        String done = ok.newTime() == null || asked.get().action() == Action.DONE ? ReminderReplyMessages.MERGED_FINISHED.formatted(ok.reminder().getContent())
                : ReminderReplyMessages.MERGED_LATER.formatted(ok.reminder().getContent(),
                        VnFormat.when(LocalDateTime.ofInstant(ok.newTime(), user.zone()), time.nowIn(user.zone()).toLocalDate()));
        var left = Arrays.stream(body.substring(split + 1).split(",")).map(Long::parseLong).filter(other -> other != id)
                .flatMap(other -> reminders.any(user.getId(), other).stream()).toList();
        return Optional.of(new OutgoingMessage((shownText == null ? "" : shownText) + done, rows(left)));
    }
}
