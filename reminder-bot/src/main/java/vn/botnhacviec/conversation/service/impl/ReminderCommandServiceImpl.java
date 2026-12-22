package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.ReminderButtonService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.reminder.service.ReminderService.CreateOutcome;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    public ReminderCommandServiceImpl(
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService,
            VietnameseTimeParser parser,
            TimeProvider time,
            ChoicePromptService choicePromptService,
            ReminderDraftService plans,
            ShownItemMemoryService shownItemMemoryService,
            ItemDeletionService itemDeletionService,
            ReminderButtonService callbacks) {
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
        this.parser = parser;
        this.time = time;
        this.choicePromptService = choicePromptService;
        this.plans = plans;
        this.shownItemMemoryService = shownItemMemoryService;
        this.itemDeletionService = itemDeletionService;
        this.callbacks = callbacks;
    }

    @Override
    public void listReminders(AppUser user, AssistantService.Out out, int offset) {
        ReplyBuilder.list(reminders.upcoming(user.getId()), user.zone(), today(user), offset).forEach(out::send);
    }

    @Override
    public boolean answerSchedule(UserContext ctx, String text, ChatReply reply) {
        AppUser user = ctx.user();
        String f = ChatLanguage.fold(ChatLanguage.reminder(text)).replaceAll("[?!.]+$", "");
        Matcher day = Pattern.compile("^(?:xem )?(?:lich )?(hom nay|ngay mai|mai|ngay kia|mot)(?: (.+))?$").matcher(f);
        if (!day.matches()) return false;
        LocalDate date = today(user).plusDays(switch (day.group(1)) {
            case "hom nay" -> 0;
            case "mai", "ngay mai" -> 1;
            default -> 2;
        });
        String topic = day.group(2) == null ? "" : day.group(2)
                .replaceAll("\\b(?:minh|toi|tui|co|lich|viec|gi|j|nao|khong|ko|k|may gio|may h|luc|nhi|phai|lam)\\b", "")
                .replaceAll("\\s+", " ").strip();
        StringBuilder result = new StringBuilder("📅 Lịch nhắc ngày " + date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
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
                if (++count == 20) break;
            }
        }
        if (count == 0 && !topic.isEmpty() && !f.matches(".*\\b(?:lich|may gio|may h|co .+ (?:khong|ko|k))\\b.*")) return false;
        if (count == 0) reply.send(ReplyBuilder.text(result + "\nChưa có lời nhắc nào."));
        conversationMemoryService.topic(ctx.account().getId(), "A", date.toString());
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
            if (ChatLanguage.fold(text).matches("^(?:nho )?nhac .*") && task.length() >= 3 && !text.endsWith("?")) {
                reply.send(choicePromptService.askTime(ctx, task));
            } else reply.send(ReplyBuilder.noTime());
            return;
        }
        // Còn sót cụm chỉ thời gian trong nội dung nghĩa là mình hiểu thiếu: hỏi lại, không đặt lịch sai.
        var missed = TimeWords.leftover(parsed.content() == null ? "" : parsed.content());
        if (missed.isPresent()) {
            reply.send(ReplyBuilder.text("Mình chưa chắc phần “" + missed.get() + "” nên chưa đặt lịch. Bạn viết rõ ngày giờ giúp mình, ví dụ “nhắc mình 20/12 7h30 đi khám”."));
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
                var message = ReplyBuilder.created(c.reminder(), index, parsed.timeDefaulted(), c.fireAdjusted(), zone, today(user));
                reply.send(new OutgoingMessage(message.text()+lunar+conflict,message.buttons()));
            }
        }
    }

    @Override
    public void delete(UserContext ctx, String arg, ChatReply reply) {
        List<Integer> nums = numbers(arg);
        if (nums.isEmpty() || !arg.matches("\\d{1,4}(?:[\\s,]+\\d{1,4})*")) {
            reply.send(ReplyBuilder.text("Gõ /xoa kèm số thứ tự trong /list, ví dụ: /xoa 2 (xóa nhiều: /xoa 1 3)"));
            return;
        }
        reply.send(itemDeletionService.askReminders(ctx.user(), ctx.account().getId(), nums));
    }

    @Override
    public void edit(AppUser user, String arg, ChatReply reply) {
        String[] p = arg.split("\\s+", 2);
        if (p.length < 2 || !p[0].matches("\\d{1,4}")) {
            reply.send(ReplyBuilder.text("Gõ /sua <số thứ tự> <thời gian mới>, ví dụ: /sua 2 9h hoặc /sua 2 thứ 6 14h nộp báo cáo"));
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
            reply.send(ReplyBuilder.text("Không có việc số " + index + ". Xem số thứ tự bằng /list"));
            return;
        }
        Reminder x = r.get();
        reply.send(ItemActions.reminder("✏️ Đã sửa: " + x.getContent() + "\n⏰ "
                + VnFormat.when(LocalDateTime.ofInstant(x.getEventAt(), zone), today(user))
                + plans.conflict(user,LocalDateTime.ofInstant(x.getEventAt(),zone),x.getId()), x.getId()));
    }

    @Override
    public void completeTask(UserContext ctx, String arg, ChatReply reply, IncomingMessage msg) {
        String num = arg.replace("#", "").strip();
        if (!num.matches("\\d{1,9}")) {
            reply.send(ReplyBuilder.text("Gõ /xong <số việc>, vd /xong 12. Xem số việc bằng /cuatoi"));
            return;
        }
        ChangeOutcome out = callbacks.completeTask(Long.parseLong(num), ctx.user(), msg);
        reply.send(ReplyBuilder.text(switch (out) {
            case ChangeOutcome.Ok ok -> "✅ Đã xong #" + num + ": " + ok.task().getTitle() + ". Mình đã báo cho nhóm!";
            case ChangeOutcome.NotFound n -> "Không có việc #" + num + ". Xem bằng /cuatoi";
            case ChangeOutcome.Forbidden f -> "Việc #" + num + " không phải của bạn.";
            case ChangeOutcome.AlreadyClosed c -> "Việc #" + num + " đã đóng rồi.";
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
        for (String p : s.split("[\\s,]+")) {
            if (p.matches("\\d{1,4}") && !out.contains(Integer.parseInt(p))) {
                out.add(Integer.parseInt(p));
            }
        }
        return out;
    }
}
