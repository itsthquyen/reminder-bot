package vn.botnhacviec.aihelp.service.impl;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import vn.botnhacviec.aihelp.constants.AiHelpCodes;
import vn.botnhacviec.aihelp.constants.AiHelpConstants;
import vn.botnhacviec.aihelp.constants.AiHelpMessages;
import vn.botnhacviec.aihelp.domain.AiRequest;
import vn.botnhacviec.aihelp.dto.PhraseLesson;
import vn.botnhacviec.aihelp.dto.Suggestion;
import vn.botnhacviec.aihelp.service.AiHelpService;
import vn.botnhacviec.aihelp.service.HardPhraseService;
import vn.botnhacviec.aihelp.service.PhraseGuesser;
import vn.botnhacviec.aihelp.service.PhraseMemory;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.dto.UserContext;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.aihelp.constants.HardPhrasePatterns.*;

/** Đoán câu vòng vo rồi hỏi lại, và phần bật tắt AI. */
@Service
public class AiHelpHandlerImpl implements FeatureHandler, HardPhraseService {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.AI_HELP.key() + ":";
    private static final String YES = "yes";
    private static final String NO = "no";
    private static final String OFFER_SEE = "ask-";
    private static final String OFFER_YES = "agree-";
    private static final String OFFER_NO = "later-";

    /** Câu đang chờ người dùng cho phép gửi đi, giữ trong bộ nhớ chứ không ghi xuống đĩa. */
    private record Offer(String token, String phrase, Instant until) {
    }

    private final AiHelpService help;
    private final PhraseGuesser rules;
    private final PhraseGuesser ai;
    private final PhraseGuesser known;
    private final PhraseMemory memory;
    private final FeatureContextService contexts;
    private final TimeProvider time;
    private final Map<Long, Offer> offers = new ConcurrentHashMap<>();

    public AiHelpHandlerImpl(AiHelpService help, @Qualifier("ruleGuesser") PhraseGuesser rules, @Qualifier("aiGuesser") PhraseGuesser ai,
            @Qualifier("memoryGuesser") PhraseGuesser known, PhraseMemory memory, FeatureContextService contexts, TimeProvider time) {
        this.help = help;
        this.rules = rules;
        this.ai = ai;
        this.known = known;
        this.memory = memory;
        this.contexts = contexts;
        this.time = time;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.AI_HELP;
    }

    // ------------------------------------------------------------------ đoán rồi hỏi lại

    private FeatureResult propose(FeatureMessage message, Suggestion guess) {
        var lesson = guess.lesson();
        contexts.open(message.accountId(), kind(), AiHelpConstants.CONFIRM_STEP, lesson == null ? guess.command()
                : String.join(AiHelpConstants.PARTS, guess.command(), lesson.phrase(), lesson.command()));
        var result = FeatureResult.of(AiHelpCodes.AI_SUGGEST).with(ResultFields.COMMAND, guess.action());
        for (var field : guess.fields().entrySet()) result = result.with(field.getKey(), field.getValue());
        return result.say(AiHelpMessages.GUESS.formatted(guess.command()),
                List.of(List.of(new Button(AiHelpMessages.YES, BUTTON + YES), new Button(AiHelpMessages.NO, BUTTON + NO))));
    }

    @Override
    public Optional<FeatureResult> lastTry(UserContext context, String text) {
        var message = FeatureMessage.of(context, text, time.nowIn(context.user().zone()));
        // Câu đã xác nhận trước đây thì làm luôn, vừa nhanh vừa không phải gửi đi đâu
        return known.guess(message).map(g -> FeatureResult.of(AiHelpCodes.AI_KNOWN).run(g.command())).or(() -> ai.guess(message).map(g -> propose(message, g)));
    }

    // ------------------------------------------------------------------ mời dùng AI

    @Override
    public Optional<Button> offer(UserContext context, String text) {
        long account = context.account().getId();
        offers.values().removeIf(o -> time.now().isAfter(o.until()));
        if (!help.available() || !help.undecided(context.user().getId()) || text.length() > AiHelpConstants.MAX_TEXT
                || ChatLanguage.sensitive(text) || SECRET.matcher(ChatLanguage.fold(text)).matches()) return Optional.empty();
        var offer = new Offer(UUID.randomUUID().toString().substring(0, 8), text, time.now().plus(AiHelpConstants.OFFER_FOR));
        offers.put(account, offer);
        return Optional.of(new Button(AiHelpMessages.OFFER_BUTTON, BUTTON + OFFER_SEE + offer.token()));
    }

    private FeatureResult answerOffer(FeatureMessage message, String data) {
        String token = data.substring(data.indexOf('-') + 1);
        var offer = offers.get(message.accountId());
        if (offer == null || !offer.token().equals(token) || time.now().isAfter(offer.until()))
            return FeatureResult.of(AiHelpCodes.AI_OFFER).say(AiHelpMessages.OFFER_GONE);
        if (data.startsWith(OFFER_SEE)) {
            var agree = new Button(AiHelpMessages.AGREE_BUTTON, BUTTON + OFFER_YES + token);
            var decline = new Button(AiHelpMessages.DECLINE_BUTTON, BUTTON + OFFER_NO + token);
            return FeatureResult.of(AiHelpCodes.AI_OFFER).say(AiHelpMessages.OFFER, List.of(List.of(agree, decline)));
        }
        offers.remove(message.accountId());
        boolean agreed = data.startsWith(OFFER_YES);
        help.change(message.userId(), s -> s.setEnabled(agreed));
        if (!agreed) return FeatureResult.of(AiHelpCodes.AI_OFF).say(AiHelpMessages.DECLINED);
        return lastTry(message.context(), offer.phrase()).orElseGet(() -> FeatureResult.of(AiHelpCodes.AI_ON).say(AiHelpMessages.STILL_NOT));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (data.startsWith(OFFER_SEE) || data.startsWith(OFFER_YES) || data.startsWith(OFFER_NO)) return Optional.of(answerOffer(message, data));
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind() && c.at(AiHelpConstants.CONFIRM_STEP))
                .map(c -> decide(message, c, data.equals(YES)));
    }

    private FeatureResult decide(FeatureMessage message, FeatureContext context, boolean yes) {
        contexts.close(message.accountId());
        if (!yes) return FeatureResult.of(AiHelpCodes.NONE).say(AiHelpMessages.DROPPED);
        String[] parts = context.value().split(AiHelpConstants.PARTS);
        if (parts.length < 3) return FeatureResult.command(parts[0]);
        memory.remember(message.userId(), new PhraseLesson(parts[1], parts[2]));
        return FeatureResult.of(AiHelpCodes.COMMAND).say(AiHelpMessages.REMEMBERED).run(parts[0]);
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (ON.matcher(said).matches()) return Optional.of(on(message));
        if (OFF.matcher(said).matches()) return Optional.of(off(message));
        if (WHY.matcher(said).matches()) {
            open(message, AiHelpConstants.TALK_STEP);
            return Optional.of(FeatureResult.of(AiHelpCodes.AI_HELP).with(ResultFields.TOPIC, "why").say(AiHelpMessages.HELP_WHY));
        }
        if (FORGET.matcher(said).matches()) return Optional.of(FeatureResult.of(AiHelpCodes.CONTEXT_FORGET).run(AiHelpMessages.FORGET));
        if (SECRET.matcher(said).matches()) return Optional.empty();
        return rules.guess(message).map(g -> propose(message, g));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(AiHelpConstants.CONFIRM_STEP) || context.at(AiHelpConstants.CLEAR_STEP)) {
            boolean yes = AGREE.matcher(message.folded()).matches();
            if (yes || ItemWordPatterns.NO.matcher(message.folded()).matches()
                    || REFUSE.matcher(message.folded()).matches()) return Optional.of(context.at(AiHelpConstants.CLEAR_STEP)
                    ? clear(message, yes) : decide(message, context, yes));
        }
        if (SECRET.matcher(message.folded()).matches()) return Optional.of(FeatureResult.ask(AiHelpMessages.SECRET));
        return handle(message).or(() -> settings(message)).or(() -> ask(message));
    }

    // ------------------------------------------------------------------ bật tắt

    private void open(FeatureMessage message, String step) {
        contexts.open(message.accountId(), kind(), step, "");
    }

    private FeatureResult on(FeatureMessage message) {
        help.change(message.userId(), s -> s.setEnabled(true));
        open(message, AiHelpConstants.TALK_STEP);
        return FeatureResult.of(AiHelpCodes.AI_ON).say(help.available() ? AiHelpMessages.ON : AiHelpMessages.NOT_AVAILABLE);
    }

    private FeatureResult off(FeatureMessage message) {
        help.change(message.userId(), s -> s.setEnabled(false));
        open(message, AiHelpConstants.TALK_STEP);
        return FeatureResult.of(AiHelpCodes.AI_OFF).say(AiHelpMessages.OFF);
    }

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        if (ON_SHORT.matcher(said).matches()) return Optional.of(on(message));
        Matcher limit = LIMIT.matcher(said);
        if (limit.matches()) {
            int count = Math.clamp(Integer.parseInt(limit.group(1)), 0, AiHelpConstants.MAX_DAILY_LIMIT);
            help.change(message.userId(), s -> s.setDailyLimit(count));
            return Optional.of(FeatureResult.of(AiHelpCodes.AI_SET).with(ResultFields.DAILY_LIMIT, limit.group(1)).say(AiHelpMessages.LIMIT.formatted(count)));
        }
        if (NOT_MONEY.matcher(said).matches()) {
            help.change(message.userId(), s -> s.setExcludeMoney(true));
            return Optional.of(FeatureResult.of(AiHelpCodes.AI_SET).with(ResultFields.EXCLUDE, "money").say(AiHelpMessages.NOT_MONEY));
        }
        if (AUTO.matcher(said).matches()) return Optional.of(FeatureResult.ask(AiHelpMessages.ALWAYS_ASKS));
        if (!CLEAR.matcher(said).matches()) return Optional.empty();
        open(message, AiHelpConstants.CLEAR_STEP);
        return Optional.of(FeatureResult.ask(AiHelpMessages.ASK_CLEAR.formatted(help.history(message.userId()).size())));
    }

    private FeatureResult clear(FeatureMessage message, boolean yes) {
        open(message, AiHelpConstants.TALK_STEP);
        if (!yes) return FeatureResult.of(AiHelpCodes.NONE).say(AiHelpMessages.KEPT);
        help.clearHistory(message.userId());
        return FeatureResult.of(AiHelpCodes.AI_HISTORY_CLEAR).say(AiHelpMessages.CLEARED);
    }

    private Optional<FeatureResult> ask(FeatureMessage message) {
        String said = message.folded();
        var info = FeatureResult.of(AiHelpCodes.AI_HELP);
        if (PRIVACY.matcher(said).matches()) return Optional.of(info.with(ResultFields.TOPIC, "privacy").say(AiHelpMessages.HELP_PRIVACY));
        if (MASKING.matcher(said).matches()) return Optional.of(info.with(ResultFields.TOPIC, "masking").say(AiHelpMessages.HELP_MASKING));
        if (PRICE.matcher(said).matches()) return Optional.of(info.with(ResultFields.TOPIC, "price").say(AiHelpMessages.HELP_PRICE));
        if (STATUS.matcher(said).matches()) {
            var setting = help.setting(message.userId());
            boolean on = setting.isEnabled() && help.available();
            return Optional.of(FeatureResult.of(AiHelpCodes.AI_STATUS)
                    .say(AiHelpMessages.STATUS.formatted(on ? AiHelpMessages.STATUS_ON
                    : AiHelpMessages.STATUS_OFF, help.usedToday(message.userId(), message.today()), setting.getDailyLimit())));
        }
        if (!HISTORY.matcher(said).matches()) return Optional.empty();
        var sent = help.history(message.userId());
        return Optional.of(FeatureResult.of(AiHelpCodes.AI_HISTORY)
                .say(sent.isEmpty() ? AiHelpMessages.HISTORY_NONE
                : AiHelpMessages.HISTORY.formatted(sent.stream().limit(AiHelpConstants.HISTORY_SHOWN).map(AiRequest::getMasked)
                .map(AiHelpMessages.HISTORY_LINE::formatted).collect(Collectors.joining()))));
    }
}
