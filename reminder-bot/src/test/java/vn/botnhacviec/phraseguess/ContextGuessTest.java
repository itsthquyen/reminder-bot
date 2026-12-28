package vn.botnhacviec.phraseguess;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.phraseguess.constants.ContextAct;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.service.impl.ContextGuesserServiceImpl;
import vn.botnhacviec.phraseguess.utils.LinearModel;
import vn.botnhacviec.phraseguess.utils.SpanTagger;
import vn.botnhacviec.phraseguess.utils.TextFeatures;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Bộ hiểu câu nói tiếp: cùng một câu, hoàn cảnh khác thì việc khác. */
class ContextGuessTest {

    private static final ContextGuesserServiceImpl GUESSER = new ContextGuesserServiceImpl(true);

    private static String command(String text, String state) {
        return GUESSER.guess(text, List.of(state.split(",")), "Ăn uống").map(g -> g.act() + " " + g.command() + " " + Math.round(g.sure() * 100)).orElse("-");
    }

    /** Train bằng Node, chạy bằng Java: lệch một chút là đoán sai mà không báo lỗi. */
    @Test
    void javaGuessesExactlyLikeTheTrainer() throws IOException {
        var acts = LinearModel.load(PhraseGuessConstants.CONTEXT_MODEL);
        for (String line : Files.readAllLines(Path.of("src/test/resources/model/context-parity.tsv"))) {
            if (!line.contains("|") || line.startsWith("#")) continue;
            String[] row = line.split("\\|", -1);
            var top = acts.rank(TextFeatures.inContext(acts, row[1], List.of(row[0].split(",")))).getFirst();
            assertThat(top.key()).as(line).isEqualTo(row[2]);
            assertThat(top.sure()).as(line).isCloseTo(Double.parseDouble(row[3]), within(0.001));
        }
    }

    @Test
    void everyActCanBeWrittenAsAPlainSentence() {
        var labels = Set.copyOf(LinearModel.load(PhraseGuessConstants.CONTEXT_MODEL).labels());
        for (String label : labels) if (!Set.of("other", ContextAct.NOTHING).contains(label)) assertThat(ContextAct.of(label)).as(label).isPresent();
        assertThat(new SpanTagger(LinearModel.load(PhraseGuessConstants.CONTEXT_SPAN_MODEL)).spans("nhân tiện dời sang 15h thứ 7 nhé", "remind.move")).isNotEmpty();
    }

    @Test
    void printsWhatItThinks() throws IOException {
        var file = Path.of("target/context-ask.txt");
        if (!Files.exists(file)) return;
        Files.write(Path.of("target/context-answer.txt"), Files.readAllLines(file).stream().filter(l -> l.contains("|")).map(l -> l + "  ⇒  " + command(l.split("\\|")[1], l.split("\\|")[0])).toList());
    }
}
