package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ReminderCommandMessages;
import vn.botnhacviec.conversation.constants.ReminderCommandPatterns;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.feature.service.ReminderSavedListener;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

@Service
public class ReminderCommandServiceImpl implements ReminderCommandService {

    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ChoicePromptService choicePromptService;
    private final ReminderDraftService plans;
    private final ShownItemMemoryService shownItemMemoryService;
    private final ItemDeletionService itemDeletionService;
    private final ReminderButtonService callbacks;
    private final List<ReminderSavedListener> savedListeners;

    public ReminderCommandServiceImpl(
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService,
            VietnameseTimeParser parser,
            TimeProvider time,
            ChoicePromptService choicePromptService,
            ReminderDraftService plans,
            ShownItemMemoryService shownItemMemoryService,
            ItemDeletionService itemDeletionService,
            ReminderButtonService callbacks,
            List<ReminderSavedListener> savedListeners) {
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
        this.parser = parser;
        this.time = time;
        this.choicePromptService = choicePromptService;
        this.plans = plans;
        this.shownItemMemoryService = shownItemMemoryService;
        this.itemDeletionService = itemDeletionService;
        this.callbacks = callbacks;
        this.savedListeners = savedListeners;
    }

    @Override
    public void listReminders(AppUser user, AssistantService.Out out, int offset) {
        ReminderReplies.list(reminders.upcoming(user.getId()), user.zone(), today(user), offset).forEach(out::send);
    }

    @Override
    public boolean answerSchedule(UserContext ctx, String text, ChatReply reply) {
        AppUser user = ctx.user();
        String f = ReminderCommandPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(ChatLanguage.reminder(text))).replaceAll("");
        Matcher day = ReminderCommandPatterns.XEM_LICH_HOM_NAY.matcher(f);
        if (!day.matches()) return false;
        LocalDate date = today(user).plusDays(switch (day.group(1)) {
            case ConversationWords.HOM_NAY -> 0;
            case ConversationWords.MAI, ConversationWords.NGAY_MAI -> 1;
            default -> 2;
        });
        String topic = day.group(2) == null ? "" : ReminderCommandPatterns.MINH_TOI_TUI_CO.matcher(day.group(2)).replaceAll("")
                .replaceAll("\\s+", " ").strip();
        StringBuilder result = new StringBuilder(ReminderCommandMessages.LICH_NHAC_NGAY.formatted(date.format(DateTimeFormatter.ofPattern(DateFormats.DAY))));
        int count = 0;
        for (Reminder item : reminders.upcoming(user.getId())) {
            LocalDateTime when = LocalDateTime.ofInstant(item.getEventAt(), user.zone());
            if (when.toLocalDate().isBefore(date) && item.recurrenceRule() != null) {
                when = item.recurrenceRule().nextAfter(date.atStartOfDay().minusMinutes(1));
            }
            if (date.equals(when.toLocalDate()) && ChatLanguage.fold(item.getContent()).contains(topic)) {
                reply.send(ItemActions.reminder((count == 0 ? result + "\n" : "")
                        + VnFormat.time(when.toLocalTime()) + " — " + item.getContent()
                        + (item.isRecurring() ? " · " + item.recurrenceRule().describe() : ""), item.getId()));
                if (++count == ConversationLimits.REMINDERS_SHOWN) break;
            }
        }
        if (count == 0 && !topic.isEmpty() && !ReminderCommandPatterns.LICH_MAY_GIO_CO.matcher(f).matches()) return false;
        if (count == 0) reply.send(ReplyBuilder.text(ReminderCommandMessages.CHUA_CO_LOI_NHAC_NAO.formatted(result)));
        conversationMemoryService.topic(ctx.account().getId(), TopicKind.AGENDA, date.toString());
        return true;
    }

    private void createReminder(UserContext ctx, String text, ChatReply reply) {
        createReminder(ctx,text,reply,null);
    }

    @Override
    public void createReminder(UserContext ctx,String text,ChatReply reply,Long debtId) {
        AppUser user = ctx.user();
        ZoneId zone = user.zone();
        ParseResult parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(zone));
        if (parsed.error() == ParseResult.Error.INVALID) {
            reply.send(ReplyBuilder.invalidTime());
            return;
        }
        if (parsed.error() == ParseResult.Error.PAST) {
            reply.send(ReplyBuilder.past());
            return;
        }
        if (!parsed.ok()) {
            String task = parsed.content() == null ? "" : parsed.content().strip();
            if (ReminderCommandPatterns.NHO_NHAC.matcher(ChatLanguage.fold(text)).matches() && task.length() >= 3 && !text.endsWith("?")) {
                reply.send(choicePromptService.askTime(ctx, task));
            } else reply.send(ReplyBuilder.noTime());
            return;
        }
        // Còn sót cụm chỉ thời gian trong nội dung nghĩa là mình hiểu thiếu: hỏi lại, không đặt lịch sai.
        var missed = TimeWords.leftover(parsed.content() == null ? "" : parsed.content());
        if (missed.isPresent()) {
            reply.send(ReplyBuilder.text(ReminderCommandMessages.MINH_CHUA_CHAC_PHAN_NEN.formatted(missed.get())));
            return;
        }
        saveReminder(ctx,parsed,text,reply,debtId);
    }

    @Override
    public void saveReminder(UserContext ctx,ParseResult parsed,String text,ChatReply reply,Long debtId) {
        AppUser user = ctx.user();
        ZoneId zone = user.zone();
        String conflict = plans.conflict(user,parsed.eventAt());
        CreateOutcome outcome = reminders.create(ctx, parsed, text,debtId);
        switch (outcome) {
            case CreateOutcome.LimitReached l -> reply.send(ReplyBuilder.limit(l.reason()));
            case CreateOutcome.Created c -> {
                shownItemMemoryService.reminder(ctx.account().getId(), c.reminder().getId());
                conversationMemoryService.touchedReminder(ctx.account().getId(), c.reminder().getId());
                String lunar = TimeWords.lunarNote(text, today(user)).map(n -> "\n" + n).orElse("");
                int index = indexOf(user.getId(), c.reminder().getId());
                var message = ReminderReplies.created(c.reminder(), index, parsed.timeDefaulted(), c.fireAdjusted(), zone, today(user));
                reply.send(new OutgoingMessage(message.text()+lunar+conflict,message.buttons()));
                savedListeners.stream().map(l -> l.afterReminder(ctx)).flatMap(Optional::stream).findFirst().ifPresent(reply::send);
            }
        }
    }

    @Override
    public void delete(UserContext ctx, String arg, ChatReply reply) {
        List<Integer> nums = numbers(arg);
        if (nums.isEmpty() || !ReminderCommandPatterns.LIST_OF_NUMBERS.matcher(arg).matches()) {
            reply.send(ReplyBuilder.text(ReminderCommandMessages.GO_XOA_KEM_SO_THU));
            return;
        }
        reply.send(itemDeletionService.askReminders(ctx.user(), ctx.account().getId(), nums));
    }

    @Override
    public void edit(AppUser user, String arg, ChatReply reply) {
        String[] p = arg.split("\\s+", 2);
        if (p.length < 2 || !ReminderCommandPatterns.LIST_NUMBER.matcher(p[0]).matches()) {
            reply.send(ReplyBuilder.text(ReminderCommandMessages.GO_SUA_SO_THU_TU));
            return;
        }
        int index = Integer.parseInt(p[0]);
        ZoneId zone = user.zone();
        ParseResult parsed = parser.parse(p[1], time.nowIn(zone));
        if (!parsed.ok()) {
            reply.send(parsed.error() == ParseResult.Error.PAST ? ReplyBuilder.past() : ReplyBuilder.noTime());
            return;
        }
        Optional<Reminder> r = reminders.edit(user, index, parsed);
        if (r.isEmpty()) {
            reply.send(ReplyBuilder.text(ReminderCommandMessages.KHONG_CO_VIEC_SO_XEM.formatted(index)));
            return;
        }
        Reminder x = r.get();
        reply.send(ItemActions.reminder(ReminderCommandMessages.DA_SUA.formatted(x.getContent(),
                VnFormat.when(LocalDateTime.ofInstant(x.getEventAt(), zone), today(user)),
                plans.conflict(user,LocalDateTime.ofInstant(x.getEventAt(),zone),x.getId())), x.getId()));
    }

    @Override
    public void completeTask(UserContext ctx, String arg, ChatReply reply, IncomingMessage msg) {
        String num = arg.replace("#", "").strip();
        if (!ReminderCommandPatterns.ID_NUMBER.matcher(num).matches()) {
            reply.send(ReplyBuilder.text(ReminderCommandMessages.GO_XONG_SO_VIEC_VD));
            return;
        }
        ChangeOutcome out = callbacks.completeTask(Long.parseLong(num), ctx.user(), msg);
        reply.send(ReplyBuilder.text(switch (out) {
            case ChangeOutcome.Ok ok -> ReminderCommandMessages.DA_XONG_MINH_BAO_CHO.formatted(num, ok.task().getTitle());
            case ChangeOutcome.NotFound n -> ReminderCommandMessages.KHONG_CO_VIEC_XEM_BANG.formatted(num);
            case ChangeOutcome.Forbidden f -> ReminderCommandMessages.VIEC_KHONG_PHAI_CUA_BAN.formatted(num);
            case ChangeOutcome.AlreadyClosed c -> ReminderCommandMessages.VIEC_DA_DONG_ROI.formatted(num);
        }));
    }

    // ------------------------------------------------------------------ tiện ích

    private int indexOf(Long userId, Long reminderId) {
        List<Reminder> list = reminders.upcoming(userId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(reminderId)) {
                return i + 1;
            }
        }
        return list.size();
    }

    @Override
    public LocalDate today(AppUser user) {
        return time.nowIn(user.zone()).toLocalDate();
    }

    private static List<Integer> numbers(String s) {
        List<Integer> out = new ArrayList<>();
        for (String p : ReminderCommandPatterns.BETWEEN_NUMBERS.split(s)) {
            if (ReminderCommandPatterns.LIST_NUMBER.matcher(p).matches() && !out.contains(Integer.parseInt(p))) {
                out.add(Integer.parseInt(p));
            }
        }
        return out;
    }
}
