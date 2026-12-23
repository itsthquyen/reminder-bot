package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.service.HardPhraseService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.ChoicePromptMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.constants.LearnedPhraseIntents;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.LearnedPhraseService;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.phraseguess.constants.GuessTopic;
import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.service.IntentGuesserService;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

@Service
public class LearnedPhraseServiceImpl implements LearnedPhraseService {

    private final IntentGuesserService guesser;
    private final HardPhraseService hardPhrases;
    private final ChoicePromptService choices;
    private final ConversationMemoryService memory;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;

    public LearnedPhraseServiceImpl(IntentGuesserService guesser, HardPhraseService hardPhrases, ChoicePromptService choices, ConversationMemoryService memory, VietnameseTimeParser parser, TimeProvider time) {
        this.parser = parser;
        this.time = time;
        this.guesser = guesser;
        this.hardPhrases = hardPhrases;
        this.choices = choices;
        this.memory = memory;
    }

    @Override
    public Optional<FeatureResult> lastTry(UserContext context, String text) {
        long account = context.account().getId();
        // Câu có ngày giờ thì phần đề nghị đặt lịch hợp hơn, trừ khi chắc chắn là việc khác
        if (ChatIntent.detect(text) == ChatIntent.TRY_TIME && !doubtsReminder(text) && canPropose(context, text)) return hardPhrases.lastTry(context, text);
        return guesser.answer(text, topic(account)).map(a -> reply(account, a)).or(() -> hardPhrases.lastTry(context, text));
    }

    @Override
    public boolean hasNoTime(UserContext context, String text) {
        if (ChatIntent.detect(text) != ChatIntent.TRY_TIME) return false;
        var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(context.user().zone()));
        return !parsed.ok() && parsed.error() != ParseResult.Error.PAST;
    }

    private boolean canPropose(UserContext context, String text) {
        var parsed = parser.parse(ChatLanguage.reminder(text), time.nowIn(context.user().zone()));
        return parsed.ok() && !choices.propose(context, text, parsed).text().equals(ChoicePromptMessages.MINH_CHUA_DAT_LICH_MUON);
    }

    private FeatureResult reply(long account, GuessAnswer answer) {
        if (answer.command() != null) return FeatureResult.command(answer.command());
        if (answer.say() != null) return FeatureResult.ask(answer.say());
        var options = answer.options().stream().map(o -> new ChoiceOption(o.label(), o.command())).toArray(ChoiceOption[]::new);
        return FeatureResult.of("GUESS_ASK").say(choices.ask(account, answer.ask(), null, options));
    }

    /** Đang nói dở về nhóm việc nào, để hiểu câu cụt. */
    private String topic(long account) {
        var topic = memory.topic(account);
        if (topic != null) return switch (topic.kind()) {
            case TopicKind.EXPENSE_REPORT, TopicKind.BUDGET, TopicKind.CORRECT_AMOUNT -> GuessTopic.MONEY;
            case TopicKind.AGENDA -> GuessTopic.SCHEDULE;
            case TopicKind.WEATHER, TopicKind.NEWS, TopicKind.BRIEFING -> GuessTopic.WEATHER_AND_NEWS;
            default -> GuessTopic.NONE;
        };
        String last = memory.recent(account).last();
        return last == null ? GuessTopic.NONE : switch (last) {
            case RecentKind.EXPENSE -> GuessTopic.MONEY;
            case RecentKind.DEBT -> GuessTopic.DEBT;
            case RecentKind.NOTE -> GuessTopic.NOTES;
            case RecentKind.REMINDER, RecentKind.FIRED_REMINDER -> GuessTopic.SCHEDULE;
            default -> GuessTopic.NONE;
        };
    }

    @Override
    public boolean betterThan(String reply, String text) {
        return ConversationPatterns.VAGUE_MONEY.matcher(reply).lookingAt() || ConversationPatterns.MONEY_GUESS.matcher(reply).lookingAt() && guesser.contradicts(text, LearnedPhraseIntents.MONEY);
    }

    @Override
    public boolean doubtsAgenda(String text) {
        return guesser.contradicts(text, LearnedPhraseIntents.AGENDA);
    }

    @Override
    public boolean doubtsNote(String text) {
        return !ConversationPatterns.FACT.matcher(ChatLanguage.fold(text)).matches() && guesser.contradicts(text, LearnedPhraseIntents.NOTES);
    }

    @Override
    public boolean doubtsReminder(String text) {
        return guesser.contradicts(text, LearnedPhraseIntents.REMINDERS);
    }
}
