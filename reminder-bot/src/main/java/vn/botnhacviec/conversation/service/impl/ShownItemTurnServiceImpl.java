package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.ShownItemTurnService;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.service.AssistantService;
import java.util.Optional;

@Service
public class ShownItemTurnServiceImpl implements ShownItemTurnService {

    private final ShownItemMemoryService shownItemMemoryService;
    private final ExpenseConversationService spending;
    private final AssistantService assistant;
    private final ItemEditService edits;
    private final LearnedPhraseService learned;

    public ShownItemTurnServiceImpl(ShownItemMemoryService shownItemMemoryService, ExpenseConversationService spending,
            AssistantService assistant, ItemEditService edits, LearnedPhraseService learned) {
        this.shownItemMemoryService = shownItemMemoryService;
        this.spending = spending;
        this.assistant = assistant;
        this.edits = edits;
        this.learned = learned;
    }

    @Override
    public boolean recallNote(ReadingTurn t, String text) {
        var reference = shownItemMemoryService.noteReference(t.user(), t.account(), text);
        if (reference.isPresent()) {
            spending.clear(t.account());
            if (reference.get().isBlank() || !assistant.search(t.user(), reference.get(), t.out())) t.say(ConversationMessages.KHONG_TIM_THAY_MUC_NAY);
            return true;
        }
        if (!NoteLanguage.recall(text) && !NoteLanguage.fieldQuestion(text)) return false;
        var kind = ChatIntent.detect(text);
        if (kind == ChatIntent.NOTES || kind == ChatIntent.REMIND) return false;
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        if (!assistant.answer(t.user(), text, t.out())) t.say(ConversationMessages.MINH_KHONG_THAY_BAN_LUU);
        return true;
    }

    @Override
    public boolean editsShownItem(ReadingTurn t, String text) {
        if (text.startsWith("/")) return false;
        Optional<OutgoingMessage> response = edits.handle(t.user(), t.account(), text);
        if (response.isEmpty()) return false;
        if (learned.betterThan(t.ctx(), response.get().text(), text) && t.understoodLate(text)) return true;
        spending.clear(t.account());
        t.reply().send(response.get());
        return true;
    }
}
