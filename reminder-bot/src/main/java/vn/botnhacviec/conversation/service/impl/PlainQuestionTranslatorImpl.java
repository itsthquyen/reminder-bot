package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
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

    public PlainQuestionTranslatorImpl(DebtLedgerService debts, ChoicePromptService choices, VietnameseTimeParser parser,
            TimeProvider time, ConversationMemoryService memory,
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
        return Decision.firstOf(new PlainQuestion(context, text), null,
                this::shortQuestions, this::alarmsAndNames, this::eventsAndDebts, this::deadlines);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PlainQuestion {
        private final UserContext context;
        private final String text;
        private FeatureMessage message;
        private String said;

        private PlainQuestion(UserContext context, String text) {
            this.context = context;
            this.text = text;
        }
    }

    /** Câu hỏi ngắn về lương, quà, ví, chi tiêu. */
    private Decision<PhraseStep> shortQuestions(PlainQuestion turn) {
        turn.message = FeatureMessage.of(turn.context, turn.text, time.nowIn(turn.context.user().zone()));
        turn.said = turn.message.folded();
        // “k” có thể là nghìn đồng nên chỉ bỏ từ đệm, không mở viết tắt
        if (SHORT_ANSWER.matcher(turn.said).matches()
                && ChatLanguage.fold(turn.text).contains(turn.said)) return Decision.of(PhraseStep.as(turn.message.text()));
        if (SPLIT_SALARY.matcher(turn.said).matches()) return Decision.of(PhraseStep.say(PlainQuestionMessages.SPLIT_SALARY));
        if (GIFT_ASK.matcher(turn.said).matches()) return Decision.of(PhraseStep.as(PlainQuestionMessages.GIFTS_COMMAND));
        if (WALLET_LEFT.matcher(turn.said).matches()) return Decision.of(PhraseStep.as(PlainQuestionMessages.WALLETS_COMMAND));
        var cost = COST_ME.matcher(turn.said);
        if (cost.matches()) return Decision.of(PhraseStep.as(PlainQuestionMessages.SPENT_COMMAND.formatted(turn.message.original(cost, 1),
                turn.message.original(cost, 2))));
        var dayOff = CANCEL_DAY.matcher(turn.said);
        if (dayOff.matches()) return Decision.of(cancel(turn.context, turn.message, turn.message.original(dayOff, 1)));
        return Decision.next();
    }

    /** Báo thức, đổi tên khoản, hỏi giờ, hỏi thời tiết. */
    private Decision<PhraseStep> alarmsAndNames(PlainQuestion turn) {
        if (ALARM_WORD.matcher(turn.said).matches()) {
            var alarm = alarm(turn.context, turn.message);
            if (!alarm.equals(PhraseStep.NONE)) return Decision.of(alarm);
        }
        var rename = RENAME_LAST.matcher(turn.said);
        var latest = rename.matches() ? book.latest(turn.context.user().getId(), 1) : List.<EntryView>of();
        if (!latest.isEmpty()) return Decision.of(PhraseStep.as(PlainQuestionMessages.RENAME_COMMAND.formatted(latest.getFirst().id(),
                turn.message.original(rename, 1))));
        var clock = clocks.answer(turn.message);
        if (clock.isPresent()) return Decision.of(PhraseStep.say(clock.get()));
        if (WEATHER_TALK.matcher(turn.said).matches() && WEATHER_QUESTION.matcher(turn.said).matches()
                && !NAMES_A_PLACE.matcher(turn.said).matches() && !ALARM_WORD.matcher(turn.said).matches()) {
            var when = WEATHER_WHEN.matcher(turn.said);
            return Decision.of(PhraseStep.as(PlainQuestionMessages.WEATHER_COMMAND.formatted(when.find()
                    ? turn.message.text().substring(when.start(), when.end()) : "").strip()));
        }
        return Decision.next();
    }

    /** Sự kiện chưa rõ giờ, hỏi lịch, hỏi ai nợ. */
    private Decision<PhraseStep> eventsAndDebts(PlainQuestion turn) {
        var event = NEW_EVENT.matcher(turn.said);
        if (event.matches() && !parser.parse(ChatLanguage.reminder(turn.message.text()), turn.message.now()).ok()) {
            memory.waitForTime(turn.context.account().getId(), turn.message.original(event, 1));
            return Decision.of(PhraseStep.say(PlainQuestionMessages.ASK_EVENT_TIME.formatted(turn.message.original(event, 1))));
        }
        if (ANY_EVENTS.matcher(turn.said).matches()) {
            var when = ALARM_WHEN.matcher(turn.said);
            return Decision.of(PhraseStep.as(PlainQuestionMessages.AGENDA_COMMAND.formatted(when.find()
                    ? " " + turn.message.text().substring(when.start(), when.end()) : "")));
        }
        var owes = OWES_HOW_MUCH.matcher(turn.said);
        if (owes.matches() && !NOT_A_PERSON.matcher(turn.said).matches()
                && debts.all(turn.context.user().getId()).stream().noneMatch(d -> named(d, owes.group(1))))
            return Decision.of(PhraseStep.say(PlainQuestionMessages.NO_DEBT_WITH.formatted(turn.message.original(owes, 1))));
        return Decision.next();
    }

    /** Hạn chót, ngày hết hạn, và câu hỏi viết tắt. */
    private Decision<PhraseStep> deadlines(PlainQuestion turn) {
        var deadline = DEADLINE.matcher(turn.said);
        if (deadline.matches() && !turn.message.question()) {
            var parsed = parser.parse(turn.message.original(deadline, 3) + " "
                    + (deadline.group(1) == null ? "" : turn.message.original(deadline, 1) + " ") + turn.message.original(deadline, 2),
                    turn.message.now());
            if (parsed.ok()) return Decision.of(new PhraseStep(null, choices.propose(turn.context, turn.message.text(), parsed)));
        }
        var expires = EXPIRES.matcher(turn.said);
        if (expires.matches() && !turn.message.question() && !ChatLanguage.sensitive(turn.text)) {
            var parsed = parser.parse(turn.message.text(), turn.message.now());
            if (parsed.ok()) return Decision.of(new PhraseStep(null, choices.propose(turn.context, turn.message.text(), parsed)));
        }
        // “còn bn ngày nữa tới tết”: chỉ mở viết tắt cho câu hỏi ngắn, không động vào nội dung cần lưu nguyên văn
        boolean shortQuestion = turn.text.length() <= MAX_EXPANDED_LENGTH && !turn.text.contains(":")
                && turn.said.contains(ConversationWords.BAO_NHIEU) && !ChatLanguage.fold(turn.text).contains(ConversationWords.BAO_NHIEU);
        return Decision.of(shortQuestion ? PhraseStep.as(turn.message.text()) : PhraseStep.NONE);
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
        return ALARM_QUERY.matcher(said).matches() ? PhraseStep.as(PlainQuestionMessages.AGENDA_COMMAND.formatted(day.isEmpty() ? ""
                : " " + day)) : PhraseStep.NONE;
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
            if (date == null || at.equals(date.toLocalDate()) || day.contains(PlainQuestionMessages.WEEKEND)
                    && at.equals(date.toLocalDate().plusDays(1))) numbers.add(i + 1);
        }
        if (numbers.isEmpty()) return PhraseStep.say(PlainQuestionMessages.NO_REMINDER_ON.formatted(day));
        return new PhraseStep(null, deletions.askReminders(context.user(), context.account().getId(), numbers));
    }

    private static boolean named(DebtView debt, String name) {
        String known = ChatLanguage.fold(debt.name());
        return known.contains(name) || name.contains(known);
    }
}
