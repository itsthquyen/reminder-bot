package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.AgendaPhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.AgendaPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.AgendaPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.AgendaPhraseTranslator;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.TreeMap;

@Service
public class AgendaPhraseTranslatorImpl implements AgendaPhraseTranslator {

    private final ReminderDraftService plans;
    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;

    public AgendaPhraseTranslatorImpl(
            ReminderDraftService plans,
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService) {
        this.plans = plans;
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public PhraseStep showAgenda(AppUser user, long account, LocalDate from, LocalDate to, String part, LocalDate today) {
        conversationMemoryService.topic(account, TopicKind.AGENDA, from.toString());
        return PhraseStep.say(agendaText(user, from, to, part, today));
    }

    @Override
    public PhraseStep agenda(AppUser user, long account, String s, String f, String low, LocalDateTime now) {
        if (AgendaPhraseTranslatorPatterns.TIEU_CHI_XAI_AN.matcher(f).matches()) return null;
        // Dạng ngắn này đã có danh sách kèm nút sửa, xóa từng lịch
        if (AgendaPhraseTranslatorPatterns.HOM_NAY_MAI_NGAY.matcher(f).matches()) return null;
        LocalDate today = now.toLocalDate(), from = null, to = null;
        var wd = AgendaPhraseTranslatorPatterns.THU_HAI_BA_TU.matcher(f);
        if (wd.find()) {
            int d = wd.group(1) != null ? Integer.parseInt(wd.group(1)) - 1 : wd.group(3) != null ? Integer.parseInt(wd.group(3)) - 1
                    : wd.group(4) != null ? 7 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(2)) + 1;
            from = to = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        } else if (AgendaPhraseTranslatorPatterns.TUAN_NAY.matcher(f).matches()) { from = today; to = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }
        else if (AgendaPhraseTranslatorPatterns.TUAN_SAU_TOI.matcher(f).matches()) { from = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)); to = from.plusDays(6); }
        else if (AgendaPhraseTranslatorPatterns.NGAY_KIA_MOT.matcher(f).matches() && AgendaPhraseTranslatorPatterns.NGAY_KIA_MOT_2.matcher(low).matches()) from = to = today.plusDays(2);
        else if (AgendaPhraseTranslatorPatterns.MAI.matcher(f).matches()) from = to = today.plusDays(1);
        else if (AgendaPhraseTranslatorPatterns.HOM_NAY_TOI_CHIEU.matcher(f).matches()) from = to = today;
        else if (EverydayText.onDate(s, today) != null) from = to = EverydayText.onDate(s, today);
        else if (AgendaPhraseTranslatorPatterns.THANG_NAY.matcher(f).matches()) { from = today; to = YearMonth.from(today).atEndOfMonth(); }
        else if (AgendaPhraseTranslatorPatterns.THANG_SAU_TOI.matcher(f).matches()) { from = YearMonth.from(today).plusMonths(1).atDay(1); to = YearMonth.from(from).atEndOfMonth(); }
        else if (AgendaPhraseTranslatorPatterns.SAP_TOI.matcher(f).matches()) { from = today; to = today.plusDays(ConversationLimits.AGENDA_DAYS); }
        String part = AgendaPhraseTranslatorPatterns.SANG.matcher(f).matches() ? "sang" : AgendaPhraseTranslatorPatterns.TRUA.matcher(f).matches() ? "trua" : AgendaPhraseTranslatorPatterns.CHIEU.matcher(f).matches() ? "chieu"
                : AgendaPhraseTranslatorPatterns.TOI_DEM.matcher(low).matches() ? "toi" : "";
        boolean free = AgendaPhraseTranslatorPatterns.RANH_TRONG_SLOT_KHOANG.matcher(f).matches() && AgendaPhraseTranslatorPatterns.LUC_NAO_KHI_MAY.matcher(f).matches();
        if (free && from != null && from.equals(to)) return PhraseStep.say(plans.freeTimes(user, from, part));
        var arrange = AgendaPhraseTranslatorPatterns.HOM_NAY_MAI_NGAY_2.matcher(f);
        if (arrange.matches()) return PhraseStep.as(AgendaPhraseTranslatorCommands.XEP_LICH.formatted(s.substring(0, arrange.end(1)), s.substring(arrange.start(2))));
        boolean ask = AgendaPhraseTranslatorPatterns.CO_NHUNG_LICH_HEN.matcher(f).matches()
                || AgendaPhraseTranslatorPatterns.GI_NAO_KHONG.matcher(f).matches() && AgendaPhraseTranslatorPatterns.LICH_HEN_BAN_RANH.matcher(f).matches();
        if (AgendaPhraseTranslatorPatterns.CON_CO_DANG_MAY.matcher(f).matches()
                || from == null && AgendaPhraseTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(f).matches()
                || from == null && AgendaPhraseTranslatorPatterns.MINH_TOI_CO_DANG.matcher(f).matches()) return PhraseStep.as("/list");
        if (ask && from != null && !AgendaPhraseTranslatorPatterns.LUU_GHI_NHO_HOP.matcher(f).matches()) return showAgenda(user, account, from, to, part, today);
        // "cái họp là lúc mấy giờ ấy nhỉ"
        var when = AgendaPhraseTranslatorPatterns.CAI_LICH_CUOC_BUOI.matcher(f);
        if (when.matches()) {
            String key = EverydayText.noun(when.group(1));
            var hits = reminders.upcoming(user.getId()).stream().filter(r -> !key.isEmpty() && (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (!hits.isEmpty()) return PhraseStep.say(AgendaPhraseTranslatorMessages.AGENDA_TEXT.formatted(String.join("\n", hits.stream().limit(ConversationLimits.MATCHES_SHOWN).map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), today)).toList())));
        }
        // "cho mình xem các báo thức đã đặt", "lời nhắc tiếp theo là gì", "cuộc họp với Nam mấy giờ"
        if (!AgendaPhraseTranslatorPatterns.AGENDA_PATTERN.matcher(f).matches() || !AgendaPhraseTranslatorPatterns.XEM_HIEN_THI_LIET.matcher(f).matches()
                || AgendaPhraseTranslatorPatterns.HAY_LAM_ON_GIUP.matcher(f).matches() && !AgendaPhraseTranslatorPatterns.MAY_GIO_NAO_KHI.matcher(f).matches()
                || AgendaPhraseTranslatorPatterns.AM_LICH_DUONG_SU.matcher(f).matches()) return null;
        String rest = AgendaPhraseTranslatorPatterns.AGENDA_PATTERN_2.matcher(AgendaPhraseTranslatorPatterns.CHO_MINH_TOI_TUI.matcher(AgendaPhraseTranslatorPatterns.AGENDA_PATTERN_3.matcher(f).replaceAll(" ")).replaceAll(" ")).replaceAll(" ").replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) return from == null ? PhraseStep.as("/list") : showAgenda(user, account, from, to, part, today);
        var hits = reminders.upcoming(user.getId()).stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + rest + " ")).toList();
        return hits.isEmpty() ? null : PhraseStep.say(AgendaPhraseTranslatorMessages.AGENDA_TEXT.formatted(String.join("\n", hits.stream().limit(ConversationLimits.MATCHES_SHOWN).map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), today)).toList())));
    }

    private String agendaText(AppUser user, LocalDate from, LocalDate to, String part, LocalDate today) {
        int a = switch (part) { case ConversationWords.TRUA -> 11; case ConversationWords.CHIEU -> 12; case ConversationWords.TOI -> 18; default -> 0; };
        int b = switch (part) { case ConversationWords.SANG -> 12; case ConversationWords.TRUA -> 14; case ConversationWords.CHIEU -> 18; default -> 24; };
        var lines = new TreeMap<LocalDateTime, String>();
        for (var r : reminders.upcoming(user.getId())) {
            var at = EverydayText.at(r, user);
            var rule = r.recurrenceRule();
            if (rule != null && at.toLocalDate().isBefore(from)) at = rule.nextAfter(from.atStartOfDay().minusMinutes(1));
            for (int i = 0; i < ConversationLimits.MAX_REPEATS_SCANNED && !at.toLocalDate().isAfter(to); i++) {
                if (!at.toLocalDate().isBefore(from) && at.getHour() >= a && at.getHour() < b) lines.merge(at, r.getContent(), (x, y) -> x + "; " + y);
                if (rule == null) break;
                at = rule.nextAfter(at);
            }
        }
        String title = AgendaPhraseTranslatorMessages.AGENDA_TEXT_TEXT.formatted((from.equals(to) ? VnFormat.dayName(from.getDayOfWeek()) + " " + EverydayText.DAY.format(from) : EverydayText.DAY.format(from) + " – " + EverydayText.DAY.format(to)), switch (part) { case ConversationWords.SANG -> AgendaPhraseTranslatorMessages.BUOI_SANG; case ConversationWords.TRUA -> AgendaPhraseTranslatorMessages.BUOI_TRUA; case ConversationWords.CHIEU -> AgendaPhraseTranslatorMessages.BUOI_CHIEU; case ConversationWords.TOI -> AgendaPhraseTranslatorMessages.BUOI_TOI; default -> ""; });
        if (lines.isEmpty()) return AgendaPhraseTranslatorMessages.BAN_CHUA_CO_LICH_NAO.formatted(title);
        var out = new StringBuilder(title);
        lines.entrySet().stream().limit(ConversationLimits.AGENDA_LINES).forEach(e -> out.append("\n").append(from.equals(to) ? VnFormat.time(e.getKey().toLocalTime()) : VnFormat.when(e.getKey(), today)).append(" — ").append(e.getValue()));
        return out.toString();
    }
}
