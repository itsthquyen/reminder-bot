package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ReminderDraftMessages;
import vn.botnhacviec.conversation.constants.ReminderDraftPatterns;
import vn.botnhacviec.conversation.dto.ReminderDraft;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReminderDraftServiceImpl implements ReminderDraftService {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final ConversationFocusService focus;
    private final ReminderService reminders;
    private final TimeProvider time;
    private final VietnameseTimeParser parser;

    public ReminderDraftServiceImpl(ConversationFocusService focus, ReminderService reminders, TimeProvider time, VietnameseTimeParser parser) {
        this.focus = focus;
        this.reminders = reminders;
        this.time = time;
        this.parser = parser;
    }

    @Override
    public void clear(long account) { focus.clear(account,FocusSlot.REMINDER_DRAFT); }
    @Override
    public ReminderDraft take(long uid,long account) {
        var draft = focus.get(account,FocusSlot.REMINDER_DRAFT,ReminderDraft.class);
        return draft != null && draft.user() == uid && focus.consume(account,FocusSlot.REMINDER_DRAFT,draft) ? draft : null;
    }

    private String preview(AppUser u,long account,String content,LocalDateTime at,boolean automatic) {
        if (content.isBlank() || content.length() > ConversationLimits.MAX_REMINDER) return ReminderDraftMessages.NOI_DUNG_CAN_DAI_TU;
        var draft = new ReminderDraft(u.getId(),content,at,u.getTimezone(),automatic,UUID.randomUUID().toString());
        focus.put(account,FocusSlot.REMINDER_DRAFT,draft,time.now().getEpochSecond()+TalkTimeouts.CONFIRMATION_SECONDS);
        String title = at == null ? ReminderDraftMessages.GHI_CHU : ReminderDraftMessages.LICH.formatted(WHEN.format(at));
        String warning = at == null || automatic ? "" : conflict(u,at);
        return ReminderDraftMessages.CHUA_LUU_NHAN_XAC_HOAC.formatted(title, content, warning,
                (at == null ? ReminderDraftMessages.GHI_CHU_2 : ReminderDraftMessages.LICH_2));
    }

    @Override
    public boolean pending(long account) { return focus.get(account,FocusSlot.REMINDER_DRAFT,ReminderDraft.class) != null; }

    @Override
    public String voice(AppUser u,long account,String raw) {
        String input = ReminderDraftPatterns.ENDING_STOPS.matcher(raw.strip()).replaceFirst("");
        String f = ChatLanguage.fold(input);
        if (input.contains("?") || input.contains("\n") || ChatLanguage.sensitive(input))
            return ReminderDraftMessages.CHUA_CO_LENH_RO_RANG;
        var note = ChatInputParser.notePrefix(input);
        if (note.isPresent()) return preview(u,account,note.get(),null,false);
        if (ReminderDraftPatterns.NHAC_DAT_LICH_HEN.matcher(f).matches()
                && !ReminderDraftPatterns.HUY_XOA_DUNG_NHAC.matcher(f).matches()) {
            var parsed = parser.parse(ChatLanguage.reminder(NaturalVietnamese.expand(input)),time.nowIn(u.zone()));
            if (parsed.ok() && parsed.recurrence() == null && parsed.remindBefore() == null && !parsed.timeDefaulted())
                return preview(u,account,parsed.content(),parsed.eventAt(),false);
        }
        return ReminderDraftMessages.CHUA_NHAN_RA_LENH_THU;
    }

    @Override
    public String auto(AppUser u,long account,String text) {
        String normalized = TextNormalizer.nfc(text).replaceAll("\\s+"," ").strip();
        var m = ReminderDraftPatterns.AUTO.matcher(ReminderDraftPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(normalized)).replaceFirst(""));
        if (!m.matches()) return null;
        LocalDate today = time.nowIn(u.zone()).toLocalDate();
        LocalDate date = today.plusDays(switch(m.group(1)) { case ConversationWords.HOM_NAY -> 0; case ConversationWords.NGAY_KIA -> 2; default -> 1; });
        if (m.group(2) != null && ReminderDraftPatterns.GIO_SANG_CHIEU_TOI.matcher(m.group(2)).matches())
            return ReminderDraftMessages.DE_DAT_DUNG_GIO_NHAN;
        var free = free(u,date,busy(u,date,null),date.atTime(8,0));
        if (free.isEmpty()) return ReminderDraftMessages.KHONG_CON_KHOANG_TRONG_30;
        if (m.group(2) == null || text.contains("?") || m.group().startsWith(ConversationWords.TIM_GIO_TRONG))
            return ReminderDraftMessages.GIO_TRONG_NGAY_NHAN_XEP.formatted(date.format(DateTimeFormatter.ofPattern("dd/MM")),
                    String.join(", ",free.stream().limit(ConversationLimits.FREE_TIMES_FIRST).map(t -> VnFormat.time(t.toLocalTime()))
                    .toList()));
        return preview(u,account,normalized.substring(m.start(2),m.end(2)),free.getFirst(),true);
    }

    @Override
    public String freeTimes(AppUser u, LocalDate date, String part) {
        int a = switch (part) { case ConversationWords.TRUA -> 11; case ConversationWords.CHIEU -> 13; case ConversationWords.TOI -> 18; default -> 8; };
        int b = switch (part) { case ConversationWords.SANG -> 12; case ConversationWords.TRUA -> 14; case ConversationWords.CHIEU -> 18; default -> 21; };
        var free = free(u,date,busy(u,date,null),date.atTime(a,0)).stream().filter(t -> t.getHour() < b).toList();
        String day = VnFormat.dayName(date.getDayOfWeek()) + " " + date.format(DateTimeFormatter.ofPattern("dd/MM"))
                + switch (part) { case ConversationWords.SANG -> ReminderDraftMessages.BUOI_SANG; case ConversationWords.TRUA ->
                        ReminderDraftMessages.BUOI_TRUA;
                        case ConversationWords.CHIEU -> ReminderDraftMessages.BUOI_CHIEU;
                        case ConversationWords.TOI -> ReminderDraftMessages.BUOI_TOI; default -> ""; };
        if (free.isEmpty()) return ReminderDraftMessages.BAN_KHONG_CON_KHOANG_TRONG.formatted(day);
        return ReminderDraftMessages.GIO_TRONG_DAT_LICH_NHAC.formatted(day,
                String.join(", ",free.stream().limit(ConversationLimits.FREE_TIMES_SHOWN).map(t -> VnFormat.time(t.toLocalTime()))
                .toList()), date.format(DateTimeFormatter.ofPattern("d/M")), VnFormat.time(free.getFirst().toLocalTime()));
    }

    private List<LocalDateTime> busy(AppUser u,LocalDate date,Long ignoreId) {
        var times = new ArrayList<LocalDateTime>();
        var from = date.atStartOfDay().minusMinutes(ConversationLimits.SLOT_MINUTES);
        var until = date.plusDays(1).atStartOfDay().plusMinutes(ConversationLimits.SLOT_MINUTES);
        for (var item : reminders.upcoming(u.getId())) {
            if (item.getId().equals(ignoreId)) continue;
            var event = LocalDateTime.ofInstant(item.getEventAt(),u.zone());
            if (event.isAfter(until)) continue;
            var rule = item.recurrenceRule();
            if (event.isBefore(from) && rule != null) event = rule.nextAfter(from.minusSeconds(1));
            while (!event.isBefore(from) && event.isBefore(until)) {
                times.add(event);
                if (rule == null) break;
                event = rule.nextAfter(event);
            }
        }
        return times;
    }

    private static boolean overlaps(List<LocalDateTime> busy, LocalDateTime at) {
        return busy.stream().anyMatch(t -> t.isAfter(at.minusMinutes(ConversationLimits.SLOT_MINUTES))
                && t.isBefore(at.plusMinutes(ConversationLimits.SLOT_MINUTES)));
    }

    private List<LocalDateTime> free(AppUser u, LocalDate date,List<LocalDateTime> busy,LocalDateTime from) {
        var result = new ArrayList<LocalDateTime>();
        var now = time.nowIn(u.zone());
        for (var t = date.atTime(8,0); t.isBefore(date.atTime(21,0)); t = t.plusMinutes(ConversationLimits.SLOT_MINUTES)) {
            if (t.isBefore(from) || !t.isAfter(now) || overlaps(busy,t)) continue;
            boolean quiet = false;
            for (int i=0; i<ConversationLimits.SLOT_MINUTES; i++) if (u.isQuiet(t.plusMinutes(i).toLocalTime())) { quiet=true; break; }
            if (!quiet) result.add(t);
        }
        return result;
    }

    @Override
    public boolean stillFree(AppUser u,LocalDateTime at) {
        return free(u,at.toLocalDate(),busy(u,at.toLocalDate(),null),at).contains(at);
    }

    @Override
    public String conflict(AppUser u,LocalDateTime at) {
        return conflict(u,at,null);
    }

    @Override
    public String conflict(AppUser u,LocalDateTime at,Long ignoreId) {
        var busy = busy(u,at.toLocalDate(),ignoreId);
        if (!overlaps(busy,at)) return "";
        var free = free(u,at.toLocalDate(),busy,at);
        return ReminderDraftMessages.CO_LICH_KHAC_CACH_DUOI.formatted((free.isEmpty() ? "" :
                ReminderDraftMessages.CO_THE_DOI_LICH_NAY.formatted(VnFormat.time(free.getFirst().toLocalTime()))));
    }
}
