package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.UnclearSentenceService;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;

@Service
public class UnclearSentenceServiceImpl implements UnclearSentenceService {

    private final ConversationFeedbackService feedback;
    private final ReminderCommandService reminderCommandService;
    private final PhraseTeachingService coach;
    private final ChoicePromptService choicePromptService;

    public UnclearSentenceServiceImpl(ConversationFeedbackService feedback, ReminderCommandService reminderCommandService,
            PhraseTeachingService coach, ChoicePromptService choicePromptService) {
        this.feedback = feedback;
        this.reminderCommandService = reminderCommandService;
        this.coach = coach;
        this.choicePromptService = choicePromptService;
    }

    @Override
    public void ask(ReadingTurn t, String text, boolean question, OutgoingMessage plain) {
        feedback.record(t.uid(), reminderCommandService.today(t.user()), FeedbackReason.UNCLEAR);
        t.reply().send(coach.offer(t.uid(), t.account(), text, choicePromptService.unsure(t.account(), text, question, plain)));
    }
}
