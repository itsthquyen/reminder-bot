package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.SentenceAnswerService;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ReadingTurn;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ContextTalkService;
import vn.botnhacviec.conversation.service.EverydayPhraseService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.service.PlainQuestionTranslator;
import vn.botnhacviec.conversation.service.UnderstandingService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.dto.UserContext;
import java.util.Optional;

@Service
public class UnderstandingServiceImpl implements UnderstandingService, ReadingTurn.Rereading {

    private final ContextTalkService contextTalk;
    private final ChoicePromptService choicePromptService;
    private final FeatureRouterService features;
    private final FeatureContextService featureContexts;
    private final PlainQuestionTranslator plainQuestions;
    private final EverydayPhraseService everyday;
    private final LearnedPhraseService learned;
    private final AssistantService assistant;
    private final SentenceAnswerService answers;

    public UnderstandingServiceImpl(ContextTalkService contextTalk, ChoicePromptService choicePromptService,
            FeatureRouterService features, FeatureContextService featureContexts, PlainQuestionTranslator plainQuestions,
            EverydayPhraseService everyday, LearnedPhraseService learned, AssistantService assistant,
            SentenceAnswerService answers) {
        this.contextTalk = contextTalk;
        this.choicePromptService = choicePromptService;
        this.features = features;
        this.featureContexts = featureContexts;
        this.plainQuestions = plainQuestions;
        this.everyday = everyday;
        this.learned = learned;
        this.assistant = assistant;
        this.answers = answers;
    }

    @Override
    public void answerFeature(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, FeatureResult result) {
        if (result.image() != null) reply.sendImage(result.image(), result.reply());
        else if (result.reply() != null) reply.send(result.reply());
        if (result.command() == null) return;
        var talking = featureContexts.current(ctx.account().getId());
        var step = everyday.early(ctx, result.command(), false);
        if (step.reply() != null) reply.send(step.reply());
        else answers.answer(new ReadingTurn(ctx, msg, reply, out, 0, this), step.text() == null ? result.command() : step.text());
        // Ghi hộ một khoản chi xong vẫn đang nói về việc cũ
        talking.ifPresent(t -> featureContexts.open(ctx.account().getId(), t.kind(), t.step(), t.value()));
    }

    @Override
    public void understand(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text) {
        attempt(ctx, msg, reply, out, text, 0);
    }

    private void attempt(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        boolean choosing = choicePromptService.waiting(ctx.account().getId(), text);
        if (!choosing && depth == 0 && msg.replyTo() == null) text = contextTalk.correction(ctx.account().getId(), text);
        var feature = choosing || msg.replyTo() != null ? Optional.<FeatureResult>empty() : features.route(ctx, text);
        if (feature.isPresent()) {
            answerFeature(ctx, msg, reply, out, feature.get());
            return;
        }
        var plain = plainQuestions.translate(ctx, text);
        if (plain.reply() != null) {
            reply.send(plain.reply());
            return;
        }
        String said = plain.text() == null ? text : plain.text();
        var step = everyday.early(ctx, said, msg.replyTo() != null);
        if (step.reply() != null) reply.send(step.reply());
        else if (choosing && step.text() != null && !step.text().equals(text)) attempt(ctx, msg, reply, out, step.text(), depth);
        else answers.answer(new ReadingTurn(ctx, msg, reply, out, depth, this), step.text() == null ? said : step.text());
    }

    /** Câu không bộ nào hiểu: thử lớp đời thường lần cuối trước khi trả lời "chưa hiểu". */
    private boolean understoodLate(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text, int depth) {
        if (depth > 0) return false;
        String plain = contextTalk.plain(ctx.account().getId(), text);
        if (!plain.equals(text)) {
            attempt(ctx, msg, reply, out, plain, depth + 1);
            return true;
        }
        var step = everyday.late(ctx, text);
        if (step.reply() != null) reply.send(step.reply());
        else if (step.text() != null) answers.answer(new ReadingTurn(ctx, msg, reply, out, depth + 1, this), step.text());
        else {
            if (learned.hasNoTime(ctx, text) && assistant.answer(ctx.user(), text, out)) return true;
            var guess = learned.lastTry(ctx, text).orElse(null);
            if (guess != null && guess.command() != null) attempt(ctx, msg, reply, out, guess.command(), depth + 1);
            else if (guess != null) answerFeature(ctx, msg, reply, out, guess);
            return guess != null;
        }
        return true;
    }

    @Override
    public void answer(UserContext ctx, IncomingMessage msg, ChatReply reply, AssistantService.Out out, String text) {
        answers.answer(new ReadingTurn(ctx, msg, reply, out, 0, this), text);
    }

    @Override
    public boolean late(ReadingTurn t, String text) {
        return understoodLate(t.ctx(), t.msg(), t.reply(), t.out(), text, t.depth());
    }

    @Override
    public void feature(ReadingTurn t, FeatureResult result) {
        answerFeature(t.ctx(), t.msg(), t.reply(), t.out(), result);
    }
}
