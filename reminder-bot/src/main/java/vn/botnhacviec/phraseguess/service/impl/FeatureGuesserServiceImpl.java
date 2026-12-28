package vn.botnhacviec.phraseguess.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.constants.PhraseGuessMessages;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.dto.GuessAnswer.Option;
import vn.botnhacviec.phraseguess.dto.GuessAnswer;
import vn.botnhacviec.phraseguess.dto.IntentGuess;
import vn.botnhacviec.phraseguess.service.FeatureGuesserService;
import vn.botnhacviec.phraseguess.utils.FeatureCommands;
import vn.botnhacviec.phraseguess.utils.LinearModel;
import vn.botnhacviec.phraseguess.utils.SpanTagger;
import vn.botnhacviec.phraseguess.utils.TextFeatures;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessConstants.*;

@Service
public class FeatureGuesserServiceImpl implements FeatureGuesserService {

    private final Map<String, LinearModel> models;
    private final FeatureCommands commands;
    private final SpanTagger spans;

    public FeatureGuesserServiceImpl(@Value("${app.phrase-guess.enabled:true}") boolean enabled) {
        this.models = enabled ? LinearModel.loadAll(PhraseGuessConstants.FEATURE_MODELS) : Map.of();
        this.commands = enabled ? new FeatureCommands(PhraseGuessConstants.FEATURE_COMMANDS, models.values().iterator().next()) : null;
        this.spans = enabled ? new SpanTagger(LinearModel.load(PhraseGuessConstants.SPAN_MODEL)) : null;
    }

    @Override
    public List<IntentGuess> guess(String feature, String text) {
        var model = models.get(feature);
        return model == null ? List.of() : model.rank(TextFeatures.of(model, text, ""));
    }

    private static boolean unreadable(String text) {
        return text.isBlank() || text.length() > MAX_TEXT || text.startsWith("/") || ChatLanguage.sensitive(text)
                || PhraseGuessPatterns.MAKE_BELIEVE.matcher(ChatLanguage.fold(text)).matches();
    }

    @Override
    public Optional<GuessAnswer> answer(String feature, String text, boolean lastChance) {
        if (unreadable(text)) return Optional.empty();
        var ranked = guess(feature, text);
        if (ranked.isEmpty()) return Optional.empty();
        if (lastChance && ranked.getFirst().key().equals(OTHER) && ranked.getFirst().sure() < CLEARLY_ELSEWHERE) ranked = ranked.subList(1, ranked.size());
        var top = ranked.getFirst();
        if (top.key().equals(OTHER) || top.sure() < (lastChance ? WORTH_SHOWING : IN_FEATURE)) return Optional.empty();
        var options = options(feature, text, ranked);
        if (options.isEmpty()) return Optional.empty();
        if (top.sure() >= SURE && options.getFirst().intent().equals(top.key())
                && PhraseGuessPatterns.VIEW_ACTION.matcher(top.key())
                .matches()) return Optional.of(GuessAnswer.run(options.getFirst().command()));
        String question = options.size() == 1 ? PhraseGuessMessages.ASK_ONE.formatted(options.getFirst().command()) : PhraseGuessMessages.ASK_MANY;
        options.add(new Option(PhraseGuessMessages.NONE_OF_THESE, PhraseGuessMessages.STOP));
        return Optional.of(GuessAnswer.ask(question, options));
    }

    /** Mỗi việc có thể góp một câu chuẩn; còn chỗ thì thêm câu nữa của việc chắc nhất. */
    private List<Option> options(String feature, String text, List<IntentGuess> ranked) {
        var found = new ArrayList<Option>();
        for (var guess : ranked.subList(0, Math.min(MAX_OPTIONS, ranked.size()))) {
            if (guess.sure() < WORTH_SHOWING || guess.key().equals(OTHER)) continue;
            add(found, feature, guess.key(), text, 1);
        }
        if (!found.isEmpty() && found.size() < MAX_OPTIONS) add(found, feature, ranked.getFirst().key(), text, MAX_OPTIONS);
        return found;
    }

    private void add(List<Option> found, String feature, String action, String text, int limit) {
        for (String command : commands.closest(feature, action, text, spans.spans(text, feature + "." + action), limit))
            if (found.size() < MAX_OPTIONS && !ChatLanguage.fold(command).equals(ChatLanguage.fold(text))
                    && found.stream().noneMatch(o -> o.command().equals(command))) found.add(new Option(command, command, action));
    }
}
