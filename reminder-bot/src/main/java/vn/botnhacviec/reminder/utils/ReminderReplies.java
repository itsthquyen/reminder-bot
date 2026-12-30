package vn.botnhacviec.reminder.utils;

import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.reminder.constants.ReminderReplyMessages;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService.Action;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Dựng tin nhắn về lời nhắc: vừa đặt, tới giờ, danh sách, tóm tắt buổi sáng. */
public final class ReminderReplies {

    private ReminderReplies() {
    }

    public static OutgoingMessage created(Reminder r, int index, boolean timeDefaulted, boolean fireAdjusted,
                                          ZoneId zone, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append(ReminderReplyMessages.DA_DAT_NHAC).append(r.getContent()).append('\n');
        sb.append("⏰ ").append(VnFormat.when(local(r.getEventAt(), zone), today));
        Recurrence rec = r.recurrenceRule();
        if (rec != null) {
            sb.append(ReminderReplyMessages.LAP_LAI).append(rec.describe());
        }
        if (r.getRemindBeforeMinutes() != null) {
            sb.append(ReminderReplyMessages.NHAC_TRUOC).append(VnFormat.duration(r.getRemindBeforeMinutes()))
                    .append(" → ").append(VnFormat.when(local(r.getFireAt(), zone), today));
            if (fireAdjusted) {
                sb.append(ReminderReplyMessages.SAT_GIO_ROI_NEN_MINH);
            }
        }
        if (timeDefaulted) {
            sb.append(ReminderReplyMessages.BAN_CHUA_NOI_GIO_NEN)
                    .append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(ReminderReplyMessages.DOI_GIO_SUA).append(index).append(" 9h");
        }
        return ItemActions.reminder(sb.toString(), r.getId()).withMoments(List.of(moment(r.getEventAt(), zone, today)));
    }

    public static List<OutgoingMessage> list(List<Reminder> items, ZoneId zone, LocalDate today, int offset) {
        if (items.isEmpty() || offset >= items.size()) {
            return List.of(OutgoingMessage.of(items.isEmpty() ? ReminderReplyMessages.BAN_CHUA_CO_VIEC_NAO : ReminderReplyMessages.HET_DANH_SACH_XEM_LAI));
        }
        List<OutgoingMessage> result = new java.util.ArrayList<>();
        int end = Math.min(items.size(), offset + ItemActions.PAGE);
        for (int i = offset; i < end; i++) {
            Reminder r = items.get(i);
            String header = i == offset ? ReminderReplyMessages.VIEC_SAP_TOI_2.formatted(items.size()) : "";
            var message = ItemActions.reminder(header + (i + 1) + ". " + (r.isRecurring() ? ReminderReplyMessages.REPEAT_MARK : "")
                    + VnFormat.when(local(r.getEventAt(), zone), today) + " — " + r.getContent(), r.getId());
            result.add(i + 1 == end && end < items.size() ? ItemActions.more(message, "reminder", end) : message);
        }
        return result;
    }

    public static OutgoingMessage due(Reminder r, ZoneId zone, LocalDate today, Instant nextOccurrence) {
        StringBuilder sb = new StringBuilder(ReminderReplyMessages.DEN_GIO).append(r.getContent());
        sb.append(ReminderReplyMessages.DUE_TIME_MARK).append(VnFormat.when(local(r.getEventAt(), zone), today));
        if (r.getRemindBeforeMinutes() != null) {
            sb.append(ReminderReplyMessages.CON).append(VnFormat.duration(r.getRemindBeforeMinutes())).append(ReminderReplyMessages.NUA_LA_DEN_GIO);
        }
        if (nextOccurrence != null) {
            sb.append(ReminderReplyMessages.LAN_TOI).append(VnFormat.when(local(nextOccurrence, zone), today));
        }
        return new OutgoingMessage(sb.toString(), dueButtons(r.getId())).withMoments(List.of(moment(r.getEventAt(), zone, today)));
    }

    /** Hàng nút dưới lời nhắc: Xong, hoãn 10 phút, 1 giờ, mai. */
    public static List<List<Button>> dueButtons(long id) {
        return List.of(
                List.of(new Button(ReminderReplyMessages.XONG, CallbackData.encode(Action.DONE, id)),
                        new Button(ReminderReplyMessages.DUE_TEXT_10_PHUT, CallbackData.encode(Action.SNOOZE_10, id))),
                List.of(new Button(ReminderReplyMessages.DUE_TEXT_1_GIO, CallbackData.encode(Action.SNOOZE_60, id)),
                        new Button(ReminderReplyMessages.MAI, CallbackData.encode(Action.TOMORROW, id))));
    }

    public static OutgoingMessage digest(List<Reminder> items, ZoneId zone, LocalDate today) {
        if (items.isEmpty()) return OutgoingMessage.of(ReminderReplyMessages.CHAO_BUOI_SANG_HOM_NAY
                + VnFormat.dayName(today.getDayOfWeek()) + ReminderReplyMessages.CHUA_CO_VIEC_NAO);
        StringBuilder sb = new StringBuilder(ReminderReplyMessages.CHAO_BUOI_SANG_HOM_NAY)
                .append(VnFormat.dayName(today.getDayOfWeek())).append(ReminderReplyMessages.BAN_CO).append(items.size())
                .append(ReminderReplyMessages.VIEC);
        for (Reminder r : items) {
            sb.append("\n• ").append(VnFormat.time(local(r.getEventAt(), zone).toLocalTime()))
                    .append(" — ").append(r.getContent());
        }
        sb.append(ReminderReplyMessages.XEM_TAT_CA_LIST);
        return OutgoingMessage.of(sb.toString());
    }

    private static OutgoingMessage.Moment moment(Instant at, ZoneId zone, LocalDate today) {
        return new OutgoingMessage.Moment(VnFormat.when(local(at, zone), today), at);
    }

    private static LocalDateTime local(Instant i, ZoneId zone) {
        return LocalDateTime.ofInstant(i, zone);
    }
}
