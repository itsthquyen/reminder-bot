package vn.botnhacviec.phraseguess.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.phraseguess.constants.ContextAct;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.dto.ContextGuess;
import vn.botnhacviec.phraseguess.service.ContextGuesserService;
import vn.botnhacviec.phraseguess.utils.ContextWriter;
import vn.botnhacviec.phraseguess.utils.LinearModel;
import vn.botnhacviec.phraseguess.utils.SpanTagger;
import vn.botnhacviec.phraseguess.utils.TextFeatures;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContextGuesserServiceImpl implements ContextGuesserService {

    private final LinearModel acts;
    private final SpanTagger spans;
    private final Map<String, Set<String>> allowed;

    public ContextGuesserServiceImpl(@Value("${app.context-guess.enabled:true}") boolean enabled) {
        this.acts = enabled ? LinearModel.load(PhraseGuessConstants.CONTEXT_MODEL) : null;
        this.spans = enabled ? new SpanTagger(LinearModel.load(PhraseGuessConstants.CONTEXT_SPAN_MODEL)) : null;
        this.allowed = enabled ? readAllowed() : Map.of();
    }

    private static Map<String, Set<String>> readAllowed() {
        try (var in = Objects.requireNonNull(ContextGuesserServiceImpl.class.getResourceAsStream(PhraseGuessConstants.CONTEXT_ALLOWED))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.startsWith("#")).map(l -> l.split("\t", 2))
                    .collect(Collectors.toMap(l -> l[0], l -> Set.of(l[1].split(","))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Không có phiên tập trung thì không thể dừng phiên. */
    private boolean possible(String act, Collection<String> state) {
        return act.equals(PhraseGuessConstants.OTHER) || act.equals(ContextAct.NOTHING)
                || state.stream().anyMatch(s -> allowed.getOrDefault(s, Set.of()).contains(act));
    }

    @Override
    public Optional<ContextGuess> guess(String text, Collection<String> state, String topic) {
        if (acts == null || state.isEmpty() || text.isBlank() || text.length() > PhraseGuessConstants.MAX_TEXT || text.startsWith("/")
                || ChatLanguage.sensitive(text)) return Optional.empty();
        var top = acts.rank(TextFeatures.inContext(acts, text, state)).stream().filter(g -> possible(g.key(), state)).findFirst().orElseThrow();
        if (top.key().equals(ContextAct.NOTHING)) return Optional.of(new ContextGuess(top.key(), top.sure(), null, true));
        if (top.key().equals(ContextAct.REMIND_MOVE.key()) && PhraseGuessPatterns.PAST_DAY.matcher(text).find()) return Optional.empty();
        // “Không phải ngăn kéo, để ở balo”: chi tiết đúng nằm sau vế phủ định
        String meant = PhraseGuessPatterns.NOT_THAT_ONE.matcher(text).replaceFirst("$1");
        return ContextAct.of(top.key()).flatMap(act -> ContextWriter.write(act, meant, spans.spans(meant, act.key()), topic)
                .map(w -> new ContextGuess(act.key(), top.sure(), w.command(), act.gentle() && !w.pointed())));
    }
}
