package vn.botnhacviec.conversation.service.impl;

import org.springframework.context.ApplicationEventPublisher;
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
import vn.botnhacviec.feature.dto.FeatureActed;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.utils.MoneyWordsReader;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.phraseguess.constants.GuessTopic;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.service.FeatureGuesserService;
import vn.botnhacviec.phraseguess.service.IntentGuesserService;
import vn.botnhacviec.user.dto.UserContext;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class LearnedPhraseServiceImpl implements LearnedPhraseService {

    private final IntentGuesserService guesser;
    private final FeatureGuesserService featureGuesser;
    private final FeatureContextService features;
    private final HardPhraseService hardPhrases;
    private final ChoicePromptService choices;
    private final ConversationMemoryService memory;
    private final VietnameseTimeParser parser;
    private final TimeProvider time;
    private final ApplicationEventPublisher events;

    public LearnedPhraseServiceImpl(IntentGuesserService guesser, FeatureGuesserService featureGuesser, FeatureContextService features, HardPhraseService hardPhrases, ChoicePromptService choices, ConversationMemoryService memory, VietnameseTimeParser parser, TimeProvider time, ApplicationEventPublisher events) {
        this.events = events;
        this.parser = parser;
        this.time = time;
        this.guesser = guesser;
        this.featureGuesser = featureGuesser;
        this.features = features;
        this.hardPhrases = hardPhrases;
        this.choices = choices;
        this.memory = memory;
    }

    /** Đang nói dở một tính năng, và câu này hợp với một việc của nó từ mức {@code least}. */
    private boolean fitsFeature(UserContext context, String text, double least) {
        var talking = features.current(context.account().getId());
        if (talking.isEmpty()) return false;
        var inside = featureGuesser.guess(talking.get().kind().key(), text);
        return !inside.isEmpty() && inside.getFirst().sure() >= least && !PhraseGuessConstants.OTHER.equals(inside.getFirst().key());
    }

    /** Không bộ nào hiểu: đoán trong món đang nói dở, hoặc món hay đi với việc vừa làm. */
    private Optional<FeatureResult> inFeature(UserContext context, String text, boolean lastChance) {
        long account = context.account().getId();
        if (belongsElsewhere(text)) return Optional.empty();
        var talking = features.current(account);
        if (talking.isPresent()) return featureGuesser.answer(talking.get().kind().key(), text, lastChance).map(a -> reply(account, a));
        // Chưa mở tính năng nào: câu có giờ hay có tiền thường là một việc mới
        if (!lastChance || MoneyWordsReader.first(text).isPresent() || parsed(context, text).eventAt() != null) return Optional.empty();
        String last = memory.recent(account).last();
        return LearnedPhraseIntents.AFTER.getOrDefault(last == null ? "" : last, List.of()).stream().map(kind -> featureGuesser.answer(kind.key(), text, true)).flatMap(Optional::stream).findFirst().map(a -> reply(account, a));
    }

    /** “Ăn trưa 50k” giữa lúc đang nói chuyện khác vẫn là ghi một khoản chi. */
    private boolean belongsElsewhere(String text) {
        var top = guesser.guess(text, GuessTopic.NONE);
        return !top.isEmpty() && top.getFirst().sure() >= PhraseGuessConstants.CLEARLY_ELSEWHERE && LearnedPhraseIntents.STANDALONE.contains(top.getFirst().key());
    }

    @Override
    public Optional<FeatureResult> lastTry(UserContext context, String text) {
        long account = context.account().getId();
        // Câu có ngày giờ thì phần đề nghị đặt lịch hợp hơn, trừ khi chắc chắn là việc khác
        if (ChatIntent.detect(text) == ChatIntent.TRY_TIME && !doubtsReminder(text) && canPropose(context, text)) return inFeature(context, text, false).or(() -> hardPhrases.lastTry(context, text));
        return inFeature(context, text, true).or(() -> guesser.answer(text, topic(account)).map(a -> reply(account, a))).or(() -> hardPhrases.lastTry(context, text));
    }

    @Override
    public boolean hasNoTime(UserContext context, String text) {
        if (ChatIntent.detect(text) != ChatIntent.TRY_TIME) return false;
        var parsed = parsed(context, text);
        return !parsed.ok() && parsed.error() != ParseResult.Error.PAST;
    }

    private ParseResult parsed(UserContext context, String text) {
        return parser.parse(ChatLanguage.reminder(text), time.nowIn(context.user().zone()));
    }

    private boolean canPropose(UserContext context, String text) {
        var parsed = parsed(context, text);
        return parsed.ok() && !choices.propose(context, text, parsed).text().equals(ChoicePromptMessages.MINH_CHUA_DAT_LICH_MUON);
    }

    private FeatureResult reply(long account, GuessAnswer answer) {
        if (answer.command() != null) return FeatureResult.of(FeatureResult.GUESS_RUN).run(answer.command());
        if (answer.say() != null) return FeatureResult.ask(answer.say());
        var options = answer.options().stream().map(o -> new ChoiceOption(o.label(), o.command())).toArray(ChoiceOption[]::new);
        var result = FeatureResult.of("GUESS_ASK").with("options", answer.options().stream().map(GuessAnswer.Option::intent).collect(Collectors.joining(","))).say(choices.ask(account, answer.ask(), null, options));
        events.publishEvent(new FeatureActed(account, result));
        return result;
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
    public boolean betterThan(UserContext context, String reply, String text) {
        return ConversationPatterns.VAGUE_MONEY.matcher(reply).lookingAt() || ConversationPatterns.OFF_TOPIC_MONEY.matcher(reply).lookingAt() && fitsFeature(context, text, PhraseGuessConstants.LIKELY) || ConversationPatterns.MONEY_GUESS.matcher(reply).lookingAt() && guesser.contradicts(text, LearnedPhraseIntents.MONEY);
    }

    @Override
    public boolean doubtsAgenda(String text) {
        return guesser.contradicts(text, LearnedPhraseIntents.AGENDA);
    }

    @Override
    public boolean doubtsNote(UserContext context, String text) {
        return fitsFeature(context, text, PhraseGuessConstants.DOUBT) || !ConversationPatterns.FACT.matcher(ChatLanguage.fold(text)).matches() && guesser.contradicts(text, LearnedPhraseIntents.NOTES);
    }

    @Override
    public boolean doubtsReminder(String text) {
        return guesser.contradicts(text, LearnedPhraseIntents.REMINDERS);
    }
}
