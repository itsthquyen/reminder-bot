package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderDraftService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.user.dto.UserContext;

@Service
public class TalkResetServiceImpl implements TalkResetService {

    private final ReminderDraftService plans;
    private final PersonalItemConversationService organizer;
    private final ExpenseConversationService spending;
    private final PhraseTeachingService coach;
    private final ShownItemMemoryService shown;
    private final AssistantService assistant;
    private final MessageSendingService sender;
    private final ConversationMemoryService memory;
    private final FeatureContextService features;

    public TalkResetServiceImpl(ReminderDraftService plans, PersonalItemConversationService organizer, ExpenseConversationService spending,
            PhraseTeachingService coach, ShownItemMemoryService shown,
                                AssistantService assistant, MessageSendingService sender, ConversationMemoryService memory, FeatureContextService features) {
        this.plans = plans;
        this.organizer = organizer;
        this.spending = spending;
        this.coach = coach;
        this.shown = shown;
        this.assistant = assistant;
        this.sender = sender;
        this.memory = memory;
        this.features = features;
    }

    @Override
    public void interrupted(long accountId) {
        plans.clear(accountId);
        organizer.clear(accountId);
        spending.clear(accountId);
        coach.clear(accountId);
        shown.clear(accountId);
    }

    @Override
    public void forget(UserContext context) {
        long account = context.account().getId();
        spending.forget(account);
        shown.clear(account);
        coach.clear(account);
        assistant.clearMemory(context.user().getId());
        sender.clearChoices(account);
        memory.forget(account);
        features.close(account);
    }
}
