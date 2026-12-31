package vn.botnhacviec.aihelp.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Câu đã xác nhận một lần thì lần sau đổi số, đổi tên vẫn hiểu; còn nói khác đi thì không đoán bừa. */
class PhraseTemplatesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "hồi nãy quất tô bún 45 cành | chi bún 45k | Hồi nãy quất tô bún 60 cành. | chi bún 60k",
            "con [TEN1] nó cầm của mình 200 cành | [TEN1] nợ mình 200k | con [TEN1] nó cầm của mình 350 cành | [TEN1] nợ mình 350k",
            "mồng 5 tháng 1 có gì không ta | lịch ngày 5/1 | mồng 7 tháng 2 có gì không ta | lịch ngày 7/2",
            "2 đứa ăn hết 90 cành | chi ăn 90k | 2 đứa ăn hết 120 cành | chi ăn 120k",
            "mai có gì vướng không ta | lịch mai | Mai có gì vướng không ta? | lịch mai",
            "bay 1.5 củ tiền điện | chi tiền điện 1.5tr | bay 2 củ tiền điện | chi tiền điện 2tr"})
    void theSameSentenceWithOtherNumbersIsUnderstood(String said, String command, String next, String expected) {
        assertThat(PhraseTemplates.apply(PhraseTemplates.of(said, command), next)).contains(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "2 đứa ăn hết 90 cành | chi ăn 90k | 3 đứa ăn hết 90 cành",
            "bay nửa củ tiền điện | chi tiền điện 500k | bay nửa củ tiền nước",
            "hồi nãy quất tô bún 45 cành | chi bún 45k | hồi nãy định quất tô bún 45 cành",
            "đổ 50 vô xe 50 | chi đổ xăng 50k | đổ 60 vô xe 50",
            "con [TEN1] nó cầm của mình 200 cành | [TEN1] nợ mình 200k | con nó cầm của mình 200 cành"})
    void anythingElseIsNotGuessed(String said, String command, String next) {
        assertThat(PhraseTemplates.apply(PhraseTemplates.of(said, command), next)).isEmpty();
    }

    @Test
    void numbersInsideHiddenNamesAreLeftAlone() {
        var lesson = PhraseTemplates.of("[TEN1] với [TEN2] góp 1 chai", "chi góp 1tr");
        assertThat(lesson.phrase()).isEqualTo("[ten1] voi [ten2] gop {1} chai");
        assertThat(lesson.command()).isEqualTo("chi góp {1}tr");
    }

    @Test
    void oddCharactersInTheSentenceAreTakenLiterally() {
        var lesson = PhraseTemplates.of("ăn (trưa) *ngon* 50 cành $", "chi ăn trưa 50k");
        assertThat(PhraseTemplates.apply(lesson, "ăn (trưa) *ngon* 70 cành $")).contains("chi ăn trưa 70k");
        assertThat(PhraseTemplates.apply(lesson, "ăn trưa ngon 70 cành")).isEmpty();
    }
}
