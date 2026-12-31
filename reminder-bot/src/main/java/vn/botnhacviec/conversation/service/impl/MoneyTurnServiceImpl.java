package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChatCommandService;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.MoneyTurnService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.feature.service.EntrySavedListener;

import java.util.List;
import java.util.Optional;

@Service
public class MoneyTurnServiceImpl implements MoneyTurnService {

    private final ExpenseConversationService spending;
    private final TransactionInterpreterService interpreter;
    private final ChatCommandService chatCommandService;
    private final ConversationMemoryService conversationMemoryService;
    private final ReminderCommandService reminderCommandService;
    private final ChoicePromptService choicePromptService;
    private final LearnedPhraseService learned;
    private final List<EntrySavedListener> savedListeners;

    public MoneyTurnServiceImpl(ExpenseConversationService spending, TransactionInterpreterService interpreter,
            ChatCommandService chatCommandService, ConversationMemoryService conversationMemoryService,
            ReminderCommandService reminderCommandService, ChoicePromptService choicePromptService,
            LearnedPhraseService learned, List<EntrySavedListener> savedListeners) {
        this.spending = spending;
        this.interpreter = interpreter;
        this.chatCommandService = chatCommandService;
        this.conversationMemoryService = conversationMemoryService;
        this.reminderCommandService = reminderCommandService;
        this.choicePromptService = choicePromptService;
        this.learned = learned;
        this.savedListeners = savedListeners;
    }

    @Override
    public boolean command(ReadingTurn t, String text) {
        if (!text.startsWith("/") && !interpreter.requested(text)) return false;
        var expense = spending.handle(t.user(), t.account(), text, t.msg(), interpreter.prepare(text));
        if (expense.isEmpty()) {
            chatCommandService.handleCommand(t.ctx(), text, t.reply(), t.msg(), t.out());
            return true;
        }
        conversationMemoryService.touchedMoney(t.account(), expense.get().text(), text, reminderCommandService.today(t.user()));
        if (t.reply().send(expense.get())) spending.delivered(t.account(), t.msg().messageId());
        return true;
    }

    @Override
    public boolean money(ReadingTurn t, String text) {
        var expense = spending.handle(t.user(), t.account(), text, t.msg(), null);
        if (expense.isEmpty()) return false;
        if (learned.betterThan(t.ctx(), expense.get().text(), text) && t.understoodLate(text)) return true;
        conversationMemoryService.touchedMoney(t.account(), expense.get().text(), text, reminderCommandService.today(t.user()));
        if (t.reply().send(choicePromptService.choices(t.uid(), t.account(), text, expense.get()))) {
            spending.delivered(t.account(), t.msg().messageId());
            if (expense.get().buttons().stream().flatMap(List::stream).anyMatch(b -> b.data().startsWith(ConversationWords.ENTRY_BUTTON)))
                savedListeners.stream().map(l -> l.afterSaved(t.ctx())).flatMap(Optional::stream).findFirst().ifPresent(t.reply()::send);
        }
        return true;
    }
}
