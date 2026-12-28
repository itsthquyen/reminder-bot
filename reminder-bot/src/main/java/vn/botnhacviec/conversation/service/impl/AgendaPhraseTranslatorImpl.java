package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.common.dto.Decision;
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
        return Decision.firstOf(new AgendaTurn(user, account, s, f, low, now), null,
                this::readDays, this::freeTime, this::showDays, this::whenIs);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class AgendaTurn {
        private final AppUser user;
        private final long account;
        private final String s;
        private final String f;
        private final String low;
        private final LocalDateTime now;
        private LocalDate today;
        private LocalDate from;
        private LocalDate to;
        private String part;

        private AgendaTurn(AppUser user, long account, String s, String f, String low, LocalDateTime now) {
            this.user = user;
            this.account = account;
            this.s = s;
            this.f = f;
            this.low = low;
            this.now = now;
        }
    }

    /** Câu hỏi về ngày nào. */
    private Decision<PhraseStep> readDays(AgendaTurn turn) {
        if (AgendaPhraseTranslatorPatterns.TIEU_CHI_XAI_AN.matcher(turn.f).matches()) return Decision.of(null);
        // Dạng ngắn này đã có danh sách kèm nút sửa, xóa từng lịch
        if (AgendaPhraseTranslatorPatterns.HOM_NAY_MAI_NGAY.matcher(turn.f).matches()) return Decision.of(null);
        turn.today = turn.now.toLocalDate();
        turn.from = null;
        turn.to = null;
        var wd = AgendaPhraseTranslatorPatterns.THU_HAI_BA_TU.matcher(turn.f);
        if (wd.find()) {
            int d = wd.group(1) != null ? Integer.parseInt(wd.group(1)) - 1 : wd.group(3) != null ? Integer.parseInt(wd.group(3)) - 1
                    : wd.group(4) != null ? 7 : List.of("hai", "ba", "tu", "nam", "sau", "bay").indexOf(wd.group(2)) + 1;
            turn.from = turn.to = turn.today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(d)));
        } else if (AgendaPhraseTranslatorPatterns.TUAN_NAY.matcher(turn.f).matches()) {
            turn.from = turn.today;
            turn.to = turn.today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        }
        else if (AgendaPhraseTranslatorPatterns.TUAN_SAU_TOI.matcher(turn.f).matches()) {
            turn.from = turn.today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
            turn.to = turn.from.plusDays(6);
        }
        else if (AgendaPhraseTranslatorPatterns.NGAY_KIA_MOT.matcher(turn.f).matches()
                && AgendaPhraseTranslatorPatterns.NGAY_KIA_MOT_2.matcher(turn.low).matches()) turn.from = turn.to = turn.today.plusDays(2);
        else if (AgendaPhraseTranslatorPatterns.MAI.matcher(turn.f).matches()) turn.from = turn.to = turn.today.plusDays(1);
        else if (AgendaPhraseTranslatorPatterns.HOM_NAY_TOI_CHIEU.matcher(turn.f).matches()) turn.from = turn.to = turn.today;
        else if (EverydayText.onDate(turn.s, turn.today) != null) turn.from = turn.to = EverydayText.onDate(turn.s, turn.today);
        else if (AgendaPhraseTranslatorPatterns.THANG_NAY.matcher(turn.f).matches()) {
            turn.from = turn.today;
            turn.to = YearMonth.from(turn.today).atEndOfMonth();
        }
        else if (AgendaPhraseTranslatorPatterns.THANG_SAU_TOI.matcher(turn.f).matches()) {
            turn.from = YearMonth.from(turn.today).plusMonths(1).atDay(1);
            turn.to = YearMonth.from(turn.from).atEndOfMonth();
        }
        else if (AgendaPhraseTranslatorPatterns.SAP_TOI.matcher(turn.f).matches()) {
            turn.from = turn.today;
            turn.to = turn.today.plusDays(ConversationLimits.AGENDA_DAYS);
        }
        return Decision.next();
    }

    /** Buổi nào, và "mai rảnh lúc nào". */
    private Decision<PhraseStep> freeTime(AgendaTurn turn) {
        turn.part = AgendaPhraseTranslatorPatterns.SANG.matcher(turn.f).matches() ? "sang"
                : AgendaPhraseTranslatorPatterns.TRUA.matcher(turn.f).matches() ? "trua"
                : AgendaPhraseTranslatorPatterns.CHIEU.matcher(turn.f).matches() ? "chieu"
                : AgendaPhraseTranslatorPatterns.TOI_DEM.matcher(turn.low).matches() ? "toi" : "";
        boolean free = AgendaPhraseTranslatorPatterns.RANH_TRONG_SLOT_KHOANG.matcher(turn.f).matches()
                && AgendaPhraseTranslatorPatterns.LUC_NAO_KHI_MAY.matcher(turn.f).matches();
        if (free && turn.from != null && turn.from.equals(turn.to)) return Decision.of(PhraseStep.say(plans.freeTimes(turn.user, turn.from, turn.part)));
        var arrange = AgendaPhraseTranslatorPatterns.HOM_NAY_MAI_NGAY_2.matcher(turn.f);
        if (arrange.matches()) return Decision.of(PhraseStep.as(AgendaPhraseTranslatorCommands.XEP_LICH.formatted(turn.s.substring(0,
                arrange.end(1)), turn.s.substring(arrange.start(2)))));
        return Decision.next();
    }

    /** "mai có lịch gì không". */
    private Decision<PhraseStep> showDays(AgendaTurn turn) {
        boolean ask = AgendaPhraseTranslatorPatterns.CO_NHUNG_LICH_HEN.matcher(turn.f).matches()
                || AgendaPhraseTranslatorPatterns.GI_NAO_KHONG.matcher(turn.f).matches()
                        && AgendaPhraseTranslatorPatterns.LICH_HEN_BAN_RANH.matcher(turn.f).matches();
        if (AgendaPhraseTranslatorPatterns.CON_CO_DANG_MAY.matcher(turn.f).matches()
                || turn.from == null && AgendaPhraseTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(turn.f).matches()
                || turn.from == null && AgendaPhraseTranslatorPatterns.MINH_TOI_CO_DANG.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/list"));
        if (ask && turn.from != null && !AgendaPhraseTranslatorPatterns.LUU_GHI_NHO_HOP.matcher(turn.f)
                .matches()) return Decision.of(showAgenda(turn.user, turn.account, turn.from, turn.to, turn.part, turn.today));
        return Decision.next();
    }

    /** "cái họp là lúc mấy giờ", "lời nhắc tiếp theo là gì". */
    private Decision<PhraseStep> whenIs(AgendaTurn turn) {
        // "cái họp là lúc mấy giờ ấy nhỉ"
        var when = AgendaPhraseTranslatorPatterns.CAI_LICH_CUOC_BUOI.matcher(turn.f);
        if (when.matches()) {
            String key = EverydayText.noun(when.group(1));
            var hits = reminders.upcoming(turn.user.getId()).stream()
                    .filter(r -> !key.isEmpty() && (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
            if (!hits.isEmpty()) return Decision.of(PhraseStep.say(AgendaPhraseTranslatorMessages.AGENDA_TEXT.formatted(String.join("\n",
                    hits.stream().limit(ConversationLimits.MATCHES_SHOWN)
                    .map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, turn.user), turn.today)).toList()))));
        }
        // "cho mình xem các báo thức đã đặt", "lời nhắc tiếp theo là gì", "cuộc họp với Nam mấy giờ"
        if (!AgendaPhraseTranslatorPatterns.AGENDA_PATTERN.matcher(turn.f).matches()
                || !AgendaPhraseTranslatorPatterns.XEM_HIEN_THI_LIET.matcher(turn.f).matches()
                || AgendaPhraseTranslatorPatterns.HAY_LAM_ON_GIUP.matcher(turn.f).matches()
                        && !AgendaPhraseTranslatorPatterns.MAY_GIO_NAO_KHI.matcher(turn.f).matches()
                || AgendaPhraseTranslatorPatterns.AM_LICH_DUONG_SU.matcher(turn.f).matches()) return Decision.of(null);
        String rest =
                Rewrite.apply(turn.f,
                        Rewrite.every(AgendaPhraseTranslatorPatterns.AGENDA_PATTERN_3, " "),
                        Rewrite.every(AgendaPhraseTranslatorPatterns.CHO_MINH_TOI_TUI, " "),
                        Rewrite.every(AgendaPhraseTranslatorPatterns.AGENDA_PATTERN_2, " "))
                        .replaceAll("\\s+", " ").strip();
        if (rest.isEmpty()) return Decision.of(turn.from == null ? PhraseStep.as("/list")
                : showAgenda(turn.user, turn.account, turn.from, turn.to, turn.part, turn.today));
        var hits = reminders.upcoming(turn.user.getId()).stream()
                .filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + rest + " ")).toList();
        return Decision.of(hits.isEmpty() ? null : PhraseStep.say(AgendaPhraseTranslatorMessages.AGENDA_TEXT.formatted(String.join("\n",
                hits.stream().limit(ConversationLimits.MATCHES_SHOWN)
                .map(r -> r.getContent() + " · " + VnFormat.when(EverydayText.at(r, turn.user), turn.today)).toList()))));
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
        String title = AgendaPhraseTranslatorMessages.AGENDA_TEXT_TEXT.formatted((from.equals(to)
                ? VnFormat.dayName(from.getDayOfWeek()) + " " + EverydayText.DAY.format(from)
                        : EverydayText.DAY.format(from) + " – " + EverydayText.DAY.format(to)),
                        switch (part) { case ConversationWords.SANG -> AgendaPhraseTranslatorMessages.BUOI_SANG;
                case ConversationWords.TRUA -> AgendaPhraseTranslatorMessages.BUOI_TRUA;
                case ConversationWords.CHIEU -> AgendaPhraseTranslatorMessages.BUOI_CHIEU;
                case ConversationWords.TOI -> AgendaPhraseTranslatorMessages.BUOI_TOI; default -> ""; });
        if (lines.isEmpty()) return AgendaPhraseTranslatorMessages.BAN_CHUA_CO_LICH_NAO.formatted(title);
        var out = new StringBuilder(title);
        lines.entrySet().stream().limit(ConversationLimits.AGENDA_LINES)
                .forEach(e -> out.append("\n").append(from.equals(to) ? VnFormat.time(e.getKey().toLocalTime())
                : VnFormat.when(e.getKey(), today)).append(" — ").append(e.getValue()));
        return out.toString();
    }
}
