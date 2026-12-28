package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ReminderChangeService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.TreeSet;

@Service
public class ReminderChangeServiceImpl implements ReminderChangeService {

    private final ReminderService reminders;
    private final TimeProvider time;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ReminderDraftService plans;
    private final VietnameseTimeParser parser;
    private final ConversationMemoryService conversationMemoryService;

    public ReminderChangeServiceImpl(ReminderService reminders, TimeProvider time,
            ShownItemMemoryService shownItemMemoryService, ReminderDraftService plans, VietnameseTimeParser parser,
            ConversationMemoryService conversationMemoryService) {
        this.reminders = reminders;
        this.time = time;
        this.shownItemMemoryService = shownItemMemoryService;
        this.plans = plans;
        this.parser = parser;
        this.conversationMemoryService = conversationMemoryService;
    }

    @Override
    public PhraseStep changed(AppUser user, long account, Reminder r, LocalDateTime at, Recurrence rule, boolean setRule, Integer before, String content) {
        var now = time.nowIn(user.zone());
        if (at != null && !at.isAfter(now)) return PhraseStep.say(ReminderPhraseTranslatorMessages.GIO_NAY_DA_QUA_ROI);
        var updated = reminders.change(user, r.getId(), at, rule, setRule, before, content);
        if (updated.isEmpty()) return PhraseStep.say(ReminderPhraseTranslatorMessages.LICH_NAY_KHONG_CON_CHO);
        var x = updated.get();
        shownItemMemoryService.reminder(account, x.getId());
        conversationMemoryService.touchedReminder(account, x.getId());
        return PhraseStep.say(ReminderPhraseTranslatorMessages.DA_SUA_LICH.formatted(x.getContent(),
                VnFormat.when(EverydayText.at(x, user), now.toLocalDate()),
                (x.recurrenceRule() == null ? "" : ReminderPhraseTranslatorMessages.LAP_LAI.formatted(x.recurrenceRule().describe())),
                (x.getRemindBeforeMinutes() == null ? ""
                : ReminderPhraseTranslatorMessages.NHAC_TRUOC.formatted(VnFormat.duration(x.getRemindBeforeMinutes()))),
                plans.conflict(user, EverydayText.at(x, user), x.getId())));
    }

    @Override
    public PhraseStep split(UserContext ctx, Reminder item, DayOfWeek day, LocalTime clock) {
        var rule = item.recurrenceRule();
        String content = item.getContent();
        var split = reminders.splitDay(ctx, item.getId(), day, clock);
        if (split.isEmpty()) return PhraseStep.say(ReminderPhraseTranslatorMessages.LICH_KHONG_LAP_VAO_CUNG.formatted(content, Recurrence.dayName(day)));
        if (split.get() instanceof ReminderService.CreateOutcome.LimitReached limit)
            return PhraseStep.say(ReminderPhraseTranslatorMessages.CHUA_DOI_GI.formatted(limit.reason()));
        var rest = new TreeSet<>(rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : rule.days());
        rest.remove(day);
        return PhraseStep.say(ReminderPhraseTranslatorMessages.DA_DOI_RIENG_CUA_SANG.formatted(Recurrence.dayName(day), content,
                VnFormat.time(clock), String.join(", ", rest.stream().map(Recurrence::dayName).toList()), VnFormat.time(rule.time())));
    }

    @Override
    public PhraseStep moveTo(AppUser user, long account, Reminder item, String words, LocalDateTime now) {
        String phrase = ReminderPhraseTranslatorPatterns.DAU_TUAN_SAU_TOI.matcher(words).replaceAll(ReminderPhraseTranslatorMessages.THU_2_TUAN_SAU);
        if (phrase.equals(TextNormalizer.fold(phrase))) phrase =
                Rewrite.apply(phrase,
                        Rewrite.every(ReminderPhraseTranslatorPatterns.THU, ReminderPhraseTranslatorMessages.THU),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.CHU_NHAT, ReminderPhraseTranslatorMessages.CHU_NHAT),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.NGAY, ReminderPhraseTranslatorMessages.NGAY),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.HOM, ReminderPhraseTranslatorMessages.HOM),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.GIO, ReminderPhraseTranslatorMessages.GIO),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.RUOI, ReminderPhraseTranslatorMessages.RUOI),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.TUAN, ReminderPhraseTranslatorMessages.TUAN),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.CUOI, ReminderPhraseTranslatorMessages.CUOI),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.TOI, ReminderPhraseTranslatorMessages.TOI),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.CHIEU, ReminderPhraseTranslatorMessages.CHIEU),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.SANG, ReminderPhraseTranslatorMessages.SANG),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.TRUA, ReminderPhraseTranslatorMessages.TRUA),
                        Rewrite.every(ReminderPhraseTranslatorPatterns.THANG, ReminderPhraseTranslatorMessages.THANG));
        boolean nextWeek = ReminderPhraseTranslatorPatterns.TUAN_SAU_TOI.matcher(ChatLanguage.fold(phrase)).matches();
        boolean dated = EverydayTextPatterns.DATEISH.matcher(phrase).find(), clock = EverydayTextPatterns.CLOCKISH.matcher(phrase).find()
                || ReminderPhraseTranslatorPatterns.GIO_RUOI.matcher(phrase).matches(),
                period = EverydayTextPatterns.PERIODISH.matcher(phrase).find();
        var parsed = parser.parse(ReminderPhraseTranslatorMessages.NHAC.formatted((nextWeek ? ReminderPhraseTranslatorMessages.NGAY_MAI : phrase)), now);
        if (!parsed.ok() && parsed.error() != ParseResult.Error.PAST || parsed.content() != null && !parsed.content().isBlank()) return null;
        if (!parsed.ok()) return PhraseStep.say(ReminderPhraseTranslatorMessages.GIO_NAY_DA_QUA_ROI);
        var old = EverydayText.at(item, user);
        if (parsed.recurrence() != null) {
            var rule = parsed.timeDefaulted() ? parsed.recurrence().changeTime(parsed.eventAt().toLocalTime(), old.toLocalTime()) : parsed.recurrence();
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        LocalDate date = nextWeek ? old.toLocalDate().plusWeeks(1) : dated ? parsed.eventAt().toLocalDate() : old.toLocalDate();
        LocalTime clockTime = clock || period ? parsed.eventAt().toLocalTime() : old.toLocalTime();
        if (clock && !period) clockTime = EverydayText.near(clockTime, phrase, old.toLocalTime());
        if (item.isRecurring()) {
            if (dated) return PhraseStep.say(ReminderPhraseTranslatorMessages.DAY_LA_LICH_LAP_LAI);
            var rule = item.recurrenceRule().changeTime(old.toLocalTime(), clockTime);
            return changed(user, account, item, rule.nextAfter(now), rule, true, null, null);
        }
        return changed(user, account, item, date.atTime(clockTime), null, false, null, null);
    }
}
