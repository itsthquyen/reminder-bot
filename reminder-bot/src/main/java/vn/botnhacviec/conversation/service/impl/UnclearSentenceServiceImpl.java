package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.service.HardPhraseService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.ReminderCommandService;
import vn.botnhacviec.conversation.service.UnclearSentenceService;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;

import java.util.ArrayList;
import java.util.List;

@Service
public class UnclearSentenceServiceImpl implements UnclearSentenceService {

    private final ConversationFeedbackService feedback;
    private final ReminderCommandService reminderCommandService;
    private final PhraseTeachingService coach;
    private final ChoicePromptService choicePromptService;
    private final HardPhraseService hardPhrases;

    public UnclearSentenceServiceImpl(ConversationFeedbackService feedback, ReminderCommandService reminderCommandService,
            PhraseTeachingService coach, ChoicePromptService choicePromptService, HardPhraseService hardPhrases) {
        this.feedback = feedback;
        this.reminderCommandService = reminderCommandService;
        this.coach = coach;
        this.choicePromptService = choicePromptService;
        this.hardPhrases = hardPhrases;
    }

    @Override
    public void ask(ReadingTurn t, String text, boolean question, OutgoingMessage plain) {
        feedback.record(t.uid(), reminderCommandService.today(t.user()), FeedbackReason.UNCLEAR);
        var message = coach.offer(t.uid(), t.account(), text, choicePromptService.unsure(t.account(), text, question, plain));
        t.reply().send(hardPhrases.offer(t.ctx(), text).map(button -> first(button, message)).orElse(message));
    }

    private static OutgoingMessage first(Button button, OutgoingMessage message) {
        List<List<Button>> rows = new ArrayList<>(List.of(List.of(button)));
        rows.addAll(message.buttons());
        return new OutgoingMessage(message.text(), rows);
    }
}
