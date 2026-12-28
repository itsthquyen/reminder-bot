package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.FiredReminderResolver;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.ReminderFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class FiredReminderResolverImpl implements FiredReminderResolver {

    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;
    private final VietnameseTimeParser parser;
    private final ChoicePromptService choicePromptService;

    public FiredReminderResolverImpl(ReminderService reminders, ConversationMemoryService conversationMemoryService,
            VietnameseTimeParser parser, ChoicePromptService choicePromptService) {
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
        this.parser = parser;
        this.choicePromptService = choicePromptService;
    }

    // ------------------------------------------------------------------ bot vừa nhắc xong

    private static final FollowUpText.Words DONE = FollowUpText.Words.of(ReminderFollowUpResolverMessages.OK_OKE_OKIE_UH_VANG);

    @Override
    public PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
        return Decision.firstOf(new FiredTurn(user, account, recent, s, g, f, now, chosen), null,
                this::done, this::readLater, this::postpone);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class FiredTurn {
        private final AppUser user;
        private final long account;
        private final RecentItem recent;
        private final String s;
        private final String g;
        private final String f;
        private final LocalDateTime now;
        private final boolean chosen;
        private Reminder item;
        private boolean plain;
        private LocalDateTime at;

        private FiredTurn(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
            this.user = user;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.f = f;
            this.now = now;
            this.chosen = chosen;
        }
    }

    /** "xong rồi", "uống rồi" sau lời nhắc uống thuốc. */
    private Decision<PhraseStep> done(FiredTurn turn) {
        var found = reminders.any(turn.user.getId(), turn.recent.reminder());
        if (found.isEmpty()) return Decision.of(null);
        turn.item = found.get();
        turn.plain = FollowUpText.plain(turn.s);
        if (ReminderFollowUpResolverPatterns.UH_OK_OKE_BIET.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.FIRED_TEXT));
        // Đúng việc vừa nhắc thì hiểu là đã làm: "uống rồi" sau "uống thuốc"
        String first = ChatLanguage.fold(turn.item.getContent()).split(" ")[0];
        if (ReminderFollowUpResolverPatterns.XONG_ROI_DONE_HOAN.matcher(turn.f).matches()
                && !ReminderFollowUpResolverPatterns.CHUA_KHONG_NUA_LAI.matcher(turn.f).matches()
                && (FollowUpText.left(turn.f, DONE, true).isEmpty() || ReminderFollowUpResolverPatterns.didTask(first).matcher(turn.f).matches())) {
            var which = which(turn.user, turn.account, turn.item, turn.chosen, turn.f);
            if (which != null) return Decision.of(which);
            reminders.act(turn.user, turn.item.getId(), ReminderService.Action.DONE);
            conversationMemoryService.answered(turn.account, turn.item.getId());
            if (conversationMemoryService.fired(turn.account).isEmpty()) conversationMemoryService.touchedReminder(turn.account, turn.item.getId());
            return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.DA_DANH_DAU_XONG.formatted(turn.item.getContent(),
                    (turn.item.isRecurring() ? ReminderFollowUpResolverMessages.LAN_TOI.formatted(VnFormat.when(EverydayText.at(turn.item,
                    turn.user), turn.now.toLocalDate())) : ""))));
        }
        return Decision.next();
    }

    /** "15 phút nữa nhắc lại", "mai nhắc lại", "lát nữa". */
    private Decision<PhraseStep> readLater(FiredTurn turn) {
        String n = TimeWords.normalize(turn.s, turn.now.toLocalDate());
        var wait = FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, ReminderFollowUpResolverMessages.NHAC_TIEP_SAU_HOAN_DOI);
        var span = FollowUpText.span(n);
        turn.at = null;
        if (span != null && FollowUpText.left(span.rest(), wait, turn.plain).isEmpty()) turn.at = turn.now.plusMinutes(span.minutes());
        var timed = turn.at == null ? FollowUpText.timed(n) : null;
        if (timed != null && FollowUpText.left(timed.rest(), wait, turn.plain).isEmpty()
                && !ReminderFollowUpResolverPatterns.NGHI_KHOI_KHONG_CAN.matcher(turn.f).matches()) {
            var parsed = parser.parse(ReminderFollowUpResolverMessages.NHAC.formatted(timed.phrase()), turn.now);
            if (parsed.ok() && parsed.recurrence() == null)
                turn.at = timed.clock() || !timed.date() ? parsed.eventAt()
                        : parsed.eventAt().toLocalDate().atTime(WeekdayRuleResolverImpl.PartTime.of(timed.phrase())
                        ? parsed.eventAt().toLocalTime() : EverydayText.eventTime(turn.item, turn.user));
        }
        if (turn.at == null && ReminderFollowUpResolverPatterns.LAT_TI_CHUT_TEO.matcher(turn.f).matches()
                && ReminderFollowUpResolverPatterns.NUA_NHAC_SAU.matcher(turn.f).matches()
                && FollowUpText.left(turn.s, wait, turn.plain).isEmpty()) turn.at = turn.now.plusMinutes(10);
        return Decision.next();
    }

    /** Dời lời nhắc vừa báo, hoặc hỏi bao lâu nữa. */
    private Decision<PhraseStep> postpone(FiredTurn turn) {
        if (turn.at != null) {
            if (!turn.at.isAfter(turn.now)) return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.GIO_NAY_DA_QUA_ROI));
            var which = which(turn.user, turn.account, turn.item, turn.chosen, turn.f);
            if (which != null) return Decision.of(which);
            var moved = reminders.postpone(turn.user, turn.item.getId(), turn.at.withSecond(0).withNano(0));
            if (moved.isEmpty()) return Decision.of(null);
            conversationMemoryService.answered(turn.account, turn.item.getId());
            conversationMemoryService.touchedReminder(turn.account, moved.get().getId());
            return Decision.of(PhraseStep.say(ReminderFollowUpResolverMessages.SE_NHAC_LAI.formatted(moved.get().getContent(),
                    VnFormat.when(turn.at.withSecond(0).withNano(0), turn.now.toLocalDate()))));
        }
        if (ReminderFollowUpResolverPatterns.VAN_CHUA_XONG_LAM.matcher(turn.f).matches())
            return Decision.of(new PhraseStep(null, choicePromptService.ask(turn.account,
                    ReminderFollowUpResolverMessages.CHUA_XONG_BAO_LAU_NUA.formatted(turn.item.getContent()), null,
                    new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA,
                            ReminderFollowUpResolverMessages.FIRED_TEXT_10_PHUT_NUA_NHAC_LAI),
                            new ChoiceOption(ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA,
                            ReminderFollowUpResolverMessages.FIRED_TEXT_1_TIENG_NUA_NHAC_LAI),
                            new ChoiceOption(ReminderFollowUpResolverMessages.MAI_CUNG_GIO,
                            ReminderFollowUpResolverMessages.MAI_NHAC_LAI))));
        return Decision.of(null);
    }

    /** Vừa nhắc nhiều việc cùng lúc mà câu trả lời không nói việc nào: hỏi lại thay vì đoán. */
    private PhraseStep which(AppUser user, long account, Reminder item, boolean chosen, String said) {
        if (chosen) return null;
        var several = conversationMemoryService.fired(account).stream().map(id -> reminders.any(user.getId(), id)).flatMap(Optional::stream).toList();
        if (several.size() < 2 || !several.stream().map(Reminder::getId).toList().contains(item.getId())) return null;
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (said.contains(first) && several.stream().filter(r -> ChatLanguage.fold(r.getContent()).startsWith(first)).count() == 1) return null;
        return new PhraseStep(null, choicePromptService.ask(account, ReminderFollowUpResolverMessages.MINH_VUA_NHAC_VIEC_BAN.formatted(several.size()), null,
                several.stream().limit(ConversationLimits.REMINDER_CHOICES)
                        .map(r -> new ChoiceOption(r.getContent(), ReminderFollowUpResolverMessages.LICH.formatted(r.getId(), said)))
                        .toArray(ChoiceOption[]::new)));
    }
}
