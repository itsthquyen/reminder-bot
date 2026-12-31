package vn.botnhacviec.phraseguess;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.keeping.constants.KeepingConstants;
import vn.botnhacviec.medicine.constants.MedicineConstants;
import vn.botnhacviec.phraseguess.constants.GuessTopic;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.constants.PhraseIntent;
import vn.botnhacviec.phraseguess.constants.SpanKind;
import vn.botnhacviec.phraseguess.service.impl.FeatureGuesserServiceImpl;
import vn.botnhacviec.phraseguess.service.impl.IntentGuesserServiceImpl;
import vn.botnhacviec.phraseguess.utils.LinearModel;
import vn.botnhacviec.phraseguess.utils.SpanTagger;
import vn.botnhacviec.phraseguess.utils.TextFeatures;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class PhraseGuessTest {

    private static final IntentGuesserServiceImpl GUESSER = new IntentGuesserServiceImpl(true);
    private static final FeatureGuesserServiceImpl FEATURES = new FeatureGuesserServiceImpl(true);
    private static final LinearModel INTENTS = LinearModel.load(PhraseGuessConstants.INTENT_MODEL);

    private static List<String[]> rows(String file) throws IOException {
        return Files.readAllLines(Path.of("src/test/resources", file)).stream().filter(l -> !l.isBlank() && !l.startsWith("#")).map(l -> l.split("\\|", -1)).toList();
    }

    /** Mô hình train bằng Node, chạy bằng Java: cắt chữ lệch một chút là đoán sai mà không báo lỗi. */
    /** Các tính năng chỉ nghe câu rõ, chưa có bộ câu để học. */
    private static final Set<FeatureKind> WITHOUT_GUESSER = EnumSet.of(FeatureKind.TEAM_TASK, FeatureKind.NEWS_WATCH, FeatureKind.AUTO_LEDGER,
            FeatureKind.FIXED_COST, FeatureKind.AUTOPILOT, FeatureKind.USUAL_ENTRY, FeatureKind.FEEDBACK);

    @Test
    void javaCutsAndScoresExactlyLikeTheTrainer() throws IOException {
        for (String[] row : rows("model/intent-parity.tsv")) {
            var features = TextFeatures.of(INTENTS, row[1], row[0]);
            assertThat(features).as(row[1]).hasSize(Integer.parseInt(row[2]));
            var top = INTENTS.rank(features).getFirst();
            assertThat(top.key()).as(row[1]).isEqualTo(row[3]);
            assertThat(top.sure()).as(row[1]).isCloseTo(Double.parseDouble(row[4]), within(0.001));
        }
    }

    @Test
    void javaPicksDetailsExactlyLikeTheTrainer() throws IOException {
        var tagger = new SpanTagger(LinearModel.load(PhraseGuessConstants.SPAN_MODEL));
        for (String[] row : rows("model/span-parity.tsv")) {
            var kinds = Arrays.stream(row[2].split(" ")).filter(k -> !k.equals(SpanKind.NOTHING)).count();
            var words = tagger.spans(row[1], row[0]).stream().mapToLong(s -> s.text().split("\\s+").length).sum();
            assertThat(words).as(row[1]).isEqualTo(kinds);
        }
    }

    @Test
    void everyLearnedIntentHasSomethingToDo() {
        var known = Arrays.stream(PhraseIntent.values()).map(PhraseIntent::key).collect(Collectors.toSet());
        assertThat(INTENTS.labels()).filteredOn(l -> !l.equals("none")).allMatch(known::contains);
        assertThat(known).allMatch(INTENTS.labels()::contains);
    }

    private static String heard(String text) {
        var a = GUESSER.answer(text, GuessTopic.NONE);
        return a.isEmpty() ? "" : a.get().command() != null ? "= " + a.get().command() : a.get().say() != null ? "! " + a.get().say() : "? " + a.get().options().getFirst().command();
    }

    @Test
    void roundaboutSentencesBecomePlainCommands() {
        assertThat(heard("hôm nay mình có đưa cho Tâm vay tạm 300k")).isEqualTo("? Tâm nợ mình 300.000 đ");
        assertThat(heard("lật tung cả nhà mà không thấy cái máy ảnh đâu")).endsWith("máy ảnh để đâu");
        assertThat(heard("thôi bỏ cái đi cà phê với Hương đi, khỏi nhắc")).startsWith("? hủy lịch đi cà phê với Hương");
    }

    @Test
    void writingIsNeverDoneWithoutAsking() throws IOException {
        for (String[] row : rows("corpus/phrases/cau-don.psv")) {
            var answer = GUESSER.answer(row[4], GuessTopic.NONE);
            if (answer.isEmpty() || answer.get().command() == null) continue;
            var intent = PhraseIntent.of(GUESSER.guess(row[4], GuessTopic.NONE).getFirst().key()).orElseThrow();
            assertThat(intent.kind()).as(row[4]).isEqualTo(PhraseIntent.Kind.READ);
        }
    }

    @Test
    void chatterIsLeftAlone() {
        for (String text : List.of("hôm nay mệt quá", "ước gì có 50 triệu mua xe", "bật đèn phòng khách", "abc", "con mèo nhà mình dễ thương lắm")) assertThat(heard(text)).as(text).isEmpty();
    }

    @Test
    void rulesAreStoppedBeforeWritingSomethingElse() {
        assertThat(GUESSER.contradicts("hộ chiếu để đâu rồi", MedicineConstants.CLOSE_INTENTS)).isTrue();
        assertThat(GUESSER.contradicts("uống sắt sáng và chiều", MedicineConstants.CLOSE_INTENTS)).isFalse();
        assertThat(GUESSER.contradicts("hộ chiếu để ngăn kéo thứ hai", KeepingConstants.CLOSE_INTENTS)).isFalse();
    }

    @Test
    void severalDebtsInOneSentenceAreNotGuessed() {
        assertThat(heard("nợ anh Nam 1tr và Hà 2tr")).isEmpty();
    }

    @Test
    void everyFeatureModelMatchesTheTrainer() throws IOException {
        for (String[] row : rows("model/feature-parity.tsv")) {
            var top = FEATURES.guess(row[0], row[1]).getFirst();
            assertThat(top.key()).as(row[1]).isEqualTo(row[2]);
            assertThat(top.sure()).as(row[1]).isCloseTo(Double.parseDouble(row[3]), within(0.001));
        }
    }

    @Test
    void everyFeatureKindHasItsOwnGuesser() {
        assertThat(Arrays.stream(FeatureKind.values()).filter(k -> !WITHOUT_GUESSER.contains(k))).allSatisfy(k -> assertThat(FEATURES.guess(k.key(), "còn gì nữa")).as(k.key()).isNotEmpty());
    }

    private static List<String> offered(FeatureKind kind, String text) {
        return FEATURES.answer(kind.key(), text, true).map(a -> a.command() != null ? List.of(a.command()) : a.options().stream().map(o -> o.intent()).toList()).orElse(List.of());
    }

    @Test
    void looseTalkInsideAFeatureIsOfferedAsItsOwnActions() {
        assertThat(offered(FeatureKind.NAG, "đừng tha cho mình vụ này nhé")).contains("NAG_ON");
        assertThat(offered(FeatureKind.RENT, "một đứa mấy tiền vậy")).contains("RENT_SPLIT");
        assertThat(offered(FeatureKind.HOUSEHOLD, "mình phải bù bao nhiêu")).isNotEmpty();
    }

    /** Câu chuẩn viết sẵn “70% thì báo mình” không được đề nghị cho người nói 90%. */
    @Test
    void numbersInOffersAreTheOnesPeopleSaid() {
        var answer = FEATURES.answer(FeatureKind.MONEY_REPORT.key(), "tới 90% thì hú mình một tiếng", true).orElseThrow();
        assertThat(answer.options()).noneMatch(o -> o.command().contains("70"));
    }

    @Test
    void changesInsideAFeatureAreAlwaysAsked() throws IOException {
        for (String[] row : rows("model/feature-parity.tsv")) {
            var answer = FEATURES.answer(row[0], row[1], true);
            if (answer.isPresent() && answer.get().command() != null) assertThat(PhraseGuessPatterns.VIEW_ACTION.matcher(row[2]).matches()).as(row[1]).isTrue();
        }
    }

    @Test
    void switchedOffMeansSilent() {
        var off = new IntentGuesserServiceImpl(false);
        assertThat(off.answer("lật tung cả nhà mà không thấy cái ví da đâu", GuessTopic.NONE)).isEmpty();
        assertThat(new FeatureGuesserServiceImpl(false).answer(FeatureKind.NAG.key(), "đừng tha cho mình vụ này", true)).isEmpty();
        assertThat(off.contradicts("tắt đèn ở phòng tắm", List.of("place.add"))).isFalse();
    }
}
