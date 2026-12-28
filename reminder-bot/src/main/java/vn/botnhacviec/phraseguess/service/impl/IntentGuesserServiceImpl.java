package vn.botnhacviec.phraseguess.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.phraseguess.constants.GuessTopic;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.constants.PhraseGuessMessages;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.constants.PhraseIntent.Kind;
import vn.botnhacviec.phraseguess.constants.PhraseIntent;
import vn.botnhacviec.phraseguess.constants.SpanKind;
import vn.botnhacviec.phraseguess.dto.GuessAnswer.Option;
import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.dto.IntentGuess;
import vn.botnhacviec.phraseguess.service.IntentGuesserService;
import vn.botnhacviec.phraseguess.utils.CommandWriter;
import vn.botnhacviec.phraseguess.utils.LinearModel;
import vn.botnhacviec.phraseguess.utils.SpanTagger;
import vn.botnhacviec.phraseguess.utils.TextFeatures;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessConstants.*;

@Service
public class IntentGuesserServiceImpl implements IntentGuesserService {

    private final boolean enabled;
    private final LinearModel intents;
    private final SpanTagger spans;

    public IntentGuesserServiceImpl(@Value("${app.phrase-guess.enabled:true}") boolean enabled) {
        this.enabled = enabled;
        this.intents = enabled ? LinearModel.load(PhraseGuessConstants.INTENT_MODEL) : null;
        this.spans = enabled ? new SpanTagger(LinearModel.load(PhraseGuessConstants.SPAN_MODEL)) : null;
    }

    @Override
    public List<IntentGuess> guess(String text, String topic) {
        return enabled ? intents.rank(TextFeatures.of(intents, text, topic)) : List.of();
    }

    private Optional<String> command(PhraseIntent intent, String text) {
        return CommandWriter.write(intent, text, spans.spans(text, intent.key()));
    }

    /** “Nợ Nam 1tr và Hà 2tr”: câu lệnh chuẩn chỉ chứa được một khoản, đoán thì mất khoản kia. */
    private boolean severalAmounts(PhraseIntent intent, String text) {
        return intent.command().contains(SpanKind.MONEY.name()) && spans.spans(text, intent.key()).stream().filter(s -> s.kind() == SpanKind.MONEY).count() > 1;
    }

    @Override
    public Optional<GuessAnswer> answer(String text, String topic) {
        if (!enabled || text.isBlank() || text.length() > MAX_TEXT || text.startsWith("/") || ChatLanguage.sensitive(text)
                || PhraseGuessPatterns.MAKE_BELIEVE.matcher(ChatLanguage.fold(text)).matches()) return Optional.empty();
        var ranked = guess(text, topic);
        var top = ranked.getFirst();
        var intent = PhraseIntent.of(top.key());
        if (top.sure() < LIKELY) return options(text, ranked);
        if (intent.isEmpty() || intent.get().kind() == Kind.NONE) return Optional.empty();
        return Optional.ofNullable(switch (intent.get().kind()) {
            case TALK -> GuessAnswer.say(talk(intent.get()));
            case GROUP -> GuessAnswer.say(PhraseGuessMessages.IN_GROUP.formatted(intent.get().say(), intent.get().example()));
            default -> work(intent.get(), text, ranked);
        });
    }

    private static String talk(PhraseIntent intent) {
        return switch (intent) {
            case BOT_WRONG -> PhraseGuessMessages.SORRY;
            case WEB_INSTALL -> PhraseGuessMessages.INSTALL_WEB;
            case UNDO_LAST -> PhraseGuessMessages.NO_UNDO;
            default -> PhraseGuessMessages.HELLO;
        };
    }

    private GuessAnswer work(PhraseIntent intent, String text, List<IntentGuess> ranked) {
        if (severalAmounts(intent, text)) return null;
        var command = command(intent, text);
        if (command.isEmpty()) return ranked.getFirst().sure() < WORTH_HINTING ? null
                : GuessAnswer.say(PhraseGuessMessages.NEED_DETAILS.formatted(intent.say(), intent.example()));
        // Chính câu lệnh chuẩn mà các bộ khác cũng không làm được: hỏi lại nữa thì thành vòng lặp
        if (same(command.get(), text)) return GuessAnswer.say(PhraseGuessMessages.NOT_POSSIBLE.formatted(intent.say(), intent.example()));
        if (intent.kind() == Kind.READ && ranked.getFirst().sure() >= SURE) return GuessAnswer.run(command.get());
        var options = new ArrayList<>(List.of(new Option(PhraseGuessMessages.YES, command.get())));
        choices(text, ranked.subList(1, MAX_OPTIONS)).stream().filter(o -> !same(o.command(), command.get())).limit(1).forEach(options::add);
        options.add(new Option(PhraseGuessMessages.NONE_OF_THESE, PhraseGuessMessages.STOP));
        return GuessAnswer.ask(PhraseGuessMessages.ASK_ONE.formatted(command.get()), options);
    }

    private static boolean same(String a, String b) {
        return ChatLanguage.fold(a).equals(ChatLanguage.fold(b));
    }

    private List<Option> choices(String text, List<IntentGuess> guesses) {
        var found = new ArrayList<Option>();
        for (var guess : guesses) {
            var intent = PhraseIntent.of(guess.key());
            if (guess.sure() < WORTH_SHOWING || intent.isEmpty()) continue;
            command(intent.get(), text).filter(c -> !same(c, text) && found.stream().noneMatch(o -> same(o.command(), c)))
                    .ifPresent(c -> found.add(new Option(c, c)));
        }
        return found;
    }

    private Optional<GuessAnswer> options(String text, List<IntentGuess> ranked) {
        if (ranked.getFirst().sure() < POSSIBLE || PhraseIntent.of(ranked.getFirst().key()).isEmpty()) return Optional.empty();
        var found = choices(text, ranked.subList(0, MAX_OPTIONS));
        if (found.isEmpty()) return Optional.empty();
        found.add(new Option(PhraseGuessMessages.NONE_OF_THESE, PhraseGuessMessages.STOP));
        return Optional.of(GuessAnswer.ask(PhraseGuessMessages.ASK_MANY, found));
    }

    @Override
    public boolean contradicts(String text, List<String> allowed) {
        if (!enabled || ChatLanguage.sensitive(text)) return false;
        var top = guess(text, GuessTopic.NONE).getFirst();
        // “Không phải việc của bot” dễ nhầm hơn các ý khác nên phải chắc hơn mới được cản
        return top.sure() >= (PhraseIntent.of(top.key()).isEmpty() ? SURE : DOUBT) && !allowed.contains(top.key());
    }
}
