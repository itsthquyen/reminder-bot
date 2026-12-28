package vn.botnhacviec.phraseguess.utils;

import vn.botnhacviec.phraseguess.constants.SpanKind;
import vn.botnhacviec.phraseguess.utils.SpanTagger.Span;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;

import static vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns.*;

/** Các câu chuẩn của từng việc trong từng tính năng, và cách chọn câu gần với lời người dùng nhất. */
public final class FeatureCommands {

    private record Template(String text, Set<Integer> features) {
    }

    private final Map<String, List<Template>> byAction = new HashMap<>();
    private final LinearModel hasher;

    public FeatureCommands(String resource, LinearModel hasher) {
        this.hasher = hasher;
        try (var in = new BufferedReader(new InputStreamReader(FeatureCommands.class.getResourceAsStream(resource), StandardCharsets.UTF_8))) {
            in.lines().map(l -> l.split("\t")).filter(c -> c.length == 3).forEach(c ->
                    byAction.computeIfAbsent(key(c[0], c[1]), k -> new ArrayList<>())
                            .add(new Template(c[2], features(FEATURE_PLACE.matcher(c[2]).replaceAll(" ")))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String key(String feature, String action) {
        return feature + "." + action;
    }

    private Set<Integer> features(String text) {
        return TextFeatures.of(hasher, text, "");
    }

    private static double likeness(Set<Integer> a, Set<Integer> b) {
        long shared = a.stream().filter(b::contains).count();
        return shared / Math.sqrt((double) a.size() * b.size());
    }

    /** Những câu chuẩn điền được, giống lời người dùng nhất đứng đầu. */
    public List<String> closest(String feature, String action, String text, List<Span> spans, int limit) {
        var said = features(text);
        return byAction.getOrDefault(key(feature, action), List.of()).stream()
                .sorted(Comparator.comparingDouble((Template t) -> likeness(said, t.features())).reversed())
                .map(t -> fill(t.text(), text, spans)).flatMap(Optional::stream).distinct().limit(limit).toList();
    }

    private static Optional<String> fill(String template, String text, List<Span> spans) {
        var place = FEATURE_PLACE.matcher(template);
        var out = new StringBuilder();
        while (place.find()) {
            var kind = SpanKind.valueOf(place.group(1));
            int index = place.group(2).isEmpty() ? 0 : Integer.parseInt(place.group(2)) - 1;
            var found = spans.stream().filter(s -> s.kind() == kind).map(s -> CommandWriter.clean(s)).filter(s -> !s.isEmpty()).toList();
            if (index >= found.size()) return Optional.empty();
            place.appendReplacement(out, Matcher.quoteReplacement(found.get(index)));
        }
        place.appendTail(out);
        return FEATURE_PLACE.matcher(template).find() ? Optional.of(out.toString()) : withSaidNumber(template, text);
    }

    /** Câu chuẩn viết sẵn “70% thì báo mình” mà người dùng nói 90 thì phải đổi thành 90; họ không nói số nào thì bỏ câu đó. */
    private static Optional<String> withSaidNumber(String template, String text) {
        var fixed = LITERAL_NUMBER.matcher(template).results().toList();
        if (fixed.isEmpty()) return Optional.of(template);
        var said = LITERAL_NUMBER.matcher(text).results().toList();
        return fixed.size() == 1 && said.size() == 1
                ? Optional.of(LITERAL_NUMBER.matcher(template).replaceFirst(Matcher.quoteReplacement(said.getFirst().group())))
                : Optional.empty();
    }
}
