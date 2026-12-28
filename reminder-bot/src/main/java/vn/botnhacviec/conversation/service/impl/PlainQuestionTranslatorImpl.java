package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.PlainQuestionMessages;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ClockAnswerService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ItemDeletionService;
import vn.botnhacviec.conversation.service.PlainQuestionTranslator;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.conversation.constants.PlainQuestionPatterns.*;

@Service
public class PlainQuestionTranslatorImpl implements PlainQuestionTranslator {

    private final DebtLedgerService debts;
    private final ChoicePromptService choices;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ConversationMemoryService memory;
    private final ReminderService reminders;
    private final ItemDeletionService deletions;
    private final ClockAnswerService clocks;
    private final ExpenseEntryService book;

    public PlainQuestionTranslatorImpl(DebtLedgerService debts, ChoicePromptService choices, VietnameseTimeParser parser, TimeProvider time, ConversationMemoryService memory,
                                       ReminderService reminders, ItemDeletionService deletions, ClockAnswerService clocks, ExpenseEntryService book) {
        this.debts = debts;
        this.choices = choices;
        this.parser = parser;
        this.time = time;
        this.memory = memory;
        this.reminders = reminders;
        this.deletions = deletions;
        this.clocks = clocks;
        this.book = book;
    }

    @Override
    public PhraseStep translate(UserContext context, String text) {
        var message = FeatureMessage.of(context, text, time.nowIn(context.user().zone()));
        String said = message.folded();
        // “k” có thể là nghìn đồng nên chỉ bỏ từ đệm, không mở viết tắt
        if (SHORT_ANSWER.matcher(said).matches() && ChatLanguage.fold(text).contains(said)) return PhraseStep.as(message.text());
        if (SPLIT_SALARY.matcher(said).matches()) return PhraseStep.say(PlainQuestionMessages.SPLIT_SALARY);
        if (GIFT_ASK.matcher(said).matches()) return PhraseStep.as(PlainQuestionMessages.GIFTS_COMMAND);
        if (WALLET_LEFT.matcher(said).matches()) return PhraseStep.as(PlainQuestionMessages.WALLETS_COMMAND);
        var cost = COST_ME.matcher(said);
        if (cost.matches()) return PhraseStep.as(PlainQuestionMessages.SPENT_COMMAND.formatted(message.original(cost, 1), message.original(cost, 2)));
        var dayOff = CANCEL_DAY.matcher(said);
        if (dayOff.matches()) return cancel(context, message, message.original(dayOff, 1));
        if (ALARM_WORD.matcher(said).matches()) {
            var alarm = alarm(context, message);
            if (!alarm.equals(PhraseStep.NONE)) return alarm;
        }
        var rename = RENAME_LAST.matcher(said);
        var latest = rename.matches() ? book.latest(context.user().getId(), 1) : List.<EntryView>of();
        if (!latest.isEmpty()) return PhraseStep.as(PlainQuestionMessages.RENAME_COMMAND.formatted(latest.getFirst().id(), message.original(rename, 1)));
        var clock = clocks.answer(message);
        if (clock.isPresent()) return PhraseStep.say(clock.get());
        if (WEATHER_TALK.matcher(said).matches() && WEATHER_QUESTION.matcher(said).matches() && !NAMES_A_PLACE.matcher(said).matches() && !ALARM_WORD.matcher(said).matches()) {
            var when = WEATHER_WHEN.matcher(said);
            return PhraseStep.as(PlainQuestionMessages.WEATHER_COMMAND.formatted(when.find() ? message.text().substring(when.start(), when.end()) : "").strip());
        }
        var event = NEW_EVENT.matcher(said);
        if (event.matches() && !parser.parse(ChatLanguage.reminder(message.text()), message.now()).ok()) {
            memory.waitForTime(context.account().getId(), message.original(event, 1));
            return PhraseStep.say(PlainQuestionMessages.ASK_EVENT_TIME.formatted(message.original(event, 1)));
        }
        if (ANY_EVENTS.matcher(said).matches()) {
            var when = ALARM_WHEN.matcher(said);
            return PhraseStep.as(PlainQuestionMessages.AGENDA_COMMAND.formatted(when.find() ? " " + message.text().substring(when.start(), when.end()) : ""));
        }
        var owes = OWES_HOW_MUCH.matcher(said);
        if (owes.matches() && !NOT_A_PERSON.matcher(said).matches() && debts.all(context.user().getId()).stream().noneMatch(d -> named(d, owes.group(1))))
            return PhraseStep.say(PlainQuestionMessages.NO_DEBT_WITH.formatted(message.original(owes, 1)));
        var deadline = DEADLINE.matcher(said);
        if (deadline.matches() && !message.question()) {
            var parsed = parser.parse(message.original(deadline, 3) + " " + (deadline.group(1) == null ? "" : message.original(deadline, 1) + " ") + message.original(deadline, 2), message.now());
            if (parsed.ok()) return new PhraseStep(null, choices.propose(context, message.text(), parsed));
        }
        var expires = EXPIRES.matcher(said);
        if (expires.matches() && !message.question() && !ChatLanguage.sensitive(text)) {
            var parsed = parser.parse(message.text(), message.now());
            if (parsed.ok()) return new PhraseStep(null, choices.propose(context, message.text(), parsed));
        }
        // “còn bn ngày nữa tới tết”: chỉ mở viết tắt cho câu hỏi ngắn, không động vào nội dung cần lưu nguyên văn
        boolean shortQuestion = text.length() <= MAX_EXPANDED_LENGTH && !text.contains(":") && said.contains(ConversationWords.BAO_NHIEU) && !ChatLanguage.fold(text).contains(ConversationWords.BAO_NHIEU);
        return shortQuestion ? PhraseStep.as(message.text()) : PhraseStep.NONE;
    }

    /** Người quen gọi lịch nhắc là “báo thức”: hủy, xem, hoặc đặt mà chưa nói giờ. */
    private PhraseStep alarm(UserContext context, FeatureMessage message) {
        String said = message.folded();
        var when = ALARM_WHEN.matcher(said);
        String day = when.find() ? message.text().substring(when.start(), when.end()) : "";
        if (ALARM_CANCEL.matcher(said).matches()) return cancel(context, message, day);
        if (parser.parse(ChatLanguage.reminder(message.text()), message.now()).ok() && ALARM_SET.matcher(said).matches()) return PhraseStep.NONE;
        if (ALARM_SET.matcher(said).matches()) {
            memory.waitForTime(context.account().getId(), PlainQuestionMessages.ALARM);
            return PhraseStep.say(PlainQuestionMessages.ASK_ALARM_TIME);
        }
        return ALARM_QUERY.matcher(said).matches() ? PhraseStep.as(PlainQuestionMessages.AGENDA_COMMAND.formatted(day.isEmpty() ? "" : " " + day)) : PhraseStep.NONE;
    }

    /** Hỏi lại trước khi hủy. Có nói ngày thì chỉ hủy lịch của ngày đó. */
    private PhraseStep cancel(UserContext context, FeatureMessage message, String day) {
        var list = reminders.upcoming(message.userId());
        if (list.isEmpty()) return PhraseStep.say(PlainQuestionMessages.NO_REMINDER);
        if (day.isEmpty() && list.size() > 1) return PhraseStep.as(PlainQuestionMessages.CANCEL_ALARM_COMMAND);
        var date = day.isEmpty() ? null : parser.parse(day, message.now()).eventAt();
        var numbers = new ArrayList<Integer>();
        for (int i = 0; i < list.size(); i++) {
            var at = LocalDate.ofInstant(list.get(i).getEventAt(), context.user().zone());
            if (date == null || at.equals(date.toLocalDate()) || day.contains(PlainQuestionMessages.WEEKEND) && at.equals(date.toLocalDate().plusDays(1))) numbers.add(i + 1);
        }
        if (numbers.isEmpty()) return PhraseStep.say(PlainQuestionMessages.NO_REMINDER_ON.formatted(day));
        return new PhraseStep(null, deletions.askReminders(context.user(), context.account().getId(), numbers));
    }

    private static boolean named(DebtView debt, String name) {
        String known = ChatLanguage.fold(debt.name());
        return known.contains(name) || name.contains(known);
    }
}
