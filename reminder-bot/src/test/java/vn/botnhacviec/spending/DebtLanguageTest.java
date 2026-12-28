package vn.botnhacviec.spending;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.language.constants.SpendingTextPatterns;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.SpendingText;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DebtLanguageTest {
    static Stream<Arguments> phrases() throws Exception {
        try (var reader=new BufferedReader(new InputStreamReader(
                DebtLanguageTest.class.getResourceAsStream("/debt-dialogues.psv"), StandardCharsets.UTF_8))) {
            return reader.lines().filter(line->!line.startsWith("#")).toList().stream()
                    .map(line->line.split("\\|"))
                    .flatMap(row->Stream.of("Nam","Lan","anh Tuấn","chị Hà","cô Hương","Bình","Séc","Huy","Minh","Lan Anh")
                            .map(who->Arguments.of(row[0],who,row[1].formatted(who))));
        }
    }

    @ParameterizedTest(name="{2} → {0}")
    @MethodSource("phrases")
    void meaning(String expected,String who,String text) {
        String normalized=SpendingText.normalizeMoney(NaturalVietnamese.expand(text)).replaceFirst("[.!?]+$","");
        var turn=DebtLanguage.parse(normalized);
        if(expected.equals("HOLD")) {
            assertThat(turn).as(text).isNull();
            return;
        }
        assertThat(turn).as(text+" / "+normalized).isNotNull();
        assertThat(turn.kind().name()).as(text).isEqualTo(expected);
        assertThat(turn.name()).as(text).isEqualTo(who);
        if(!expected.matches("CLOSE|COLLECT|ASK_.*")) {
            var amount=SpendingTextPatterns.MONEY.matcher(turn.amount());
            assertThat(amount.matches()).as(text).isTrue();
            assertThat(SpendingText.parseAmount(amount.group(1),amount.group(2))).as(text).isEqualTo(750000L);
        }
    }
}
