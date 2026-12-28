package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.TalkControlService;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.PhotoRecallService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.service.TalkResetService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.messaging.service.MessageSendingService;

@Service
public class TalkControlServiceImpl implements TalkControlService {

    private final ChannelRegistry channels;
    private final ShownItemMemoryService shownItemMemoryService;
    private final PhraseTeachingService coach;
    private final ExpenseConversationService spending;
    private final TalkResetService talkReset;
    private final PhotoRecallService photoRecall;
    private final SharedPhraseService shared;
    private final MessageSendingService sender;

    public TalkControlServiceImpl(ChannelRegistry channels, ShownItemMemoryService shownItemMemoryService,
            PhraseTeachingService coach, ExpenseConversationService spending, TalkResetService talkReset,
            PhotoRecallService photoRecall, SharedPhraseService shared, MessageSendingService sender) {
        this.channels = channels;
        this.shownItemMemoryService = shownItemMemoryService;
        this.coach = coach;
        this.spending = spending;
        this.talkReset = talkReset;
        this.photoRecall = photoRecall;
        this.shared = shared;
        this.sender = sender;
    }

    @Override
    public boolean control(ReadingTurn t, String text, String intent) {
        if (ConversationPatterns.XOA_RUT_LAI_THU.matcher(intent).matches()) {
            t.say(shared.withdraw(t.uid()));
            return true;
        }
        if (intent.equals(ConversationWords.QUEN_NGU_CANH)) {
            talkReset.forget(t.ctx());
            t.say(ConversationMessages.DA_QUEN_NGU_CANH_TAM);
            return true;
        }
        if (photoRecall.byOrder(t.ctx(), intent, t.out(), t.reply())) return true;
        if (!channels.get(t.msg().channel()).orElseThrow().supportsButtons()
                && !ConversationPatterns.ROUTE_PATTERN.matcher(text).matches()) sender.clearChoices(t.account());
        var training = coach.control(t.user(), t.account(), text);
        if (training.isEmpty()) return false;
        spending.clear(t.account());
        shownItemMemoryService.clear(t.account());
        t.reply().send(training.get());
        return true;
    }
}
