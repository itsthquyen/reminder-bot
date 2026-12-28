package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.UnclearSentenceService;
import vn.botnhacviec.conversation.service.PlainTalkService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import java.util.Optional;

@Service
public class PlainTalkServiceImpl implements PlainTalkService {

    private final ExpenseConversationService spending;
    private final LearnedPhraseService learned;
    private final ReminderCommandService reminderCommandService;
    private final AssistantService assistant;
    private final PhotoRecallService photoRecall;
    private final ChoicePromptService choicePromptService;
    private final UnclearSentenceService unclearSentences;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    public PlainTalkServiceImpl(ExpenseConversationService spending, LearnedPhraseService learned,
            ReminderCommandService reminderCommandService, AssistantService assistant, PhotoRecallService photoRecall,
            ChoicePromptService choicePromptService, UnclearSentenceService unclearSentences, VietnameseTimeParser parser,
            TimeProvider time) {
        this.spending = spending;
        this.learned = learned;
        this.reminderCommandService = reminderCommandService;
        this.assistant = assistant;
        this.photoRecall = photoRecall;
        this.choicePromptService = choicePromptService;
        this.unclearSentences = unclearSentences;
        this.parser = parser;
        this.time = time;
    }

    @Override
    public boolean reminds(ReadingTurn t, String text, Optional<Long> linkedDebt) {
        if (ChatInputParser.notePrefix(text).isPresent() || ChatIntent.detect(text) != ChatIntent.REMIND) return false;
        spending.clear(t.account());
        // “Tới 16h chủ nhật hãy nhắc”: không nêu việc thì là nói về lời nhắc đang bàn, đừng đặt lịch tên “tới hãy”
        if (linkedDebt.isEmpty() && learned.namesNoTask(t.ctx(), text)) {
            if (!t.understoodLate(text)) t.say(ConversationMessages.REMIND_WHAT);
            return true;
        }
        if (linkedDebt.isPresent() || !learned.doubtsReminder(text) || !t.understoodLate(text))
            reminderCommandService.createReminder(t.ctx(), text, t.reply(), linkedDebt.orElse(null));
        return true;
    }

    @Override
    public void plainTalk(ReadingTurn t, String text, Optional<Long> linkedDebt) {
        Optional<String> note = ChatInputParser.notePrefix(text);
        if (note.isPresent()) {
            t.reply().send(assistant.saveText(t.user(), note.get(), t.out()));
            return;
        }
        if (ConversationPatterns.GUI_LAI_XEM_ANH.matcher(ChatLanguage.fold(text)).matches()) {
            photoRecall.latest(t.ctx(), t.out(), t.reply());
            return;
        }
        switch (ChatIntent.detect(text)) {
            case SAVE -> {
                if (!learned.doubtsNote(t.ctx(), text)) t.reply().send(assistant.saveText(t.user(), text, t.out()));
                else if (!t.understoodLate(text)) t.reply().send(choicePromptService.unsure(t.account(), text, false, ReplyBuilder.noTime()));
            }
            case NOTES -> assistant.list(t.user(), t.out(), 0);
            case SCHEDULE -> reminderCommandService.listReminders(t.user(), t.out(), 0);
            case IGNORE -> {
                if (!t.understoodLate(text)) t.say(ConversationMessages.MINH_KHONG_TAO_HAY_THAY);
            }
            case ASK -> question(t, text);
            case REMIND -> reminderCommandService.createReminder(t.ctx(), text, t.reply(), linkedDebt.orElse(null));
            case TRY_TIME -> tryTime(t, text);
        }
    }

    private void question(ReadingTurn t, String text) {
        if (learned.doubtsAgenda(text) && t.understoodLate(text) || reminderCommandService.answerSchedule(t.ctx(), text, t.reply())
                || assistant.answer(t.user(), text, t.out()) || t.understoodLate(text)) return;
        unclearSentences.ask(t, text, true, ReplyBuilder.text(ConversationMessages.MINH_KHONG_THAY_BAN_LUU_2));
    }

    private void tryTime(ReadingTurn t, String text) {
        var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(t.user().zone()));
        if (t.understoodLate(text)) return;
        if (parsed.ok() || parsed.error() == ParseResult.Error.PAST) t.reply().send(choicePromptService.propose(t.ctx(), text, parsed));
        else if (t.depth() == 0 || !assistant.answer(t.user(), text, t.out())) unclearSentences.ask(t, text, false, ReplyBuilder.noTime());
    }
}
