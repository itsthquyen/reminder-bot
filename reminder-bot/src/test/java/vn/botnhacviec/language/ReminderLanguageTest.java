package vn.botnhacviec.language;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderLanguageTest {
    private final VietnameseTimeParser parser=new VietnameseTimeParser();
    private static final LocalDateTime NOW=LocalDateTime.parse("2026-12-15T10:00");

    @ParameterizedTest(name="{2}")
    @CsvFileSource(resources="/reminder-stories.psv", delimiter='|')
    void everydayPhrases(String first,String second,String message,String task) {
        understandsChat(message,task,first,second,0);
    }

    static Stream<Arguments> reminders() throws Exception {
        try (var reader=new BufferedReader(new InputStreamReader(
                ReminderLanguageTest.class.getResourceAsStream("/reminder-dialogues.psv"),StandardCharsets.UTF_8))) {
            return reader.lines().filter(s->!s.startsWith("#")).toList().stream().map(s->s.split("\\|"))
                    .flatMap(r->Stream.of("gọi mẹ","nộp báo cáo","họp nhóm","đón bé","kiểm tra email",
                            "uống nước","đi bộ","tưới cây","học tiếng Anh","mang hồ sơ","đóng tiền điện","trả nợ Nam")
                            .map(task->Arguments.of(r[2].replace("@",task),task,r[0],r[1],Integer.parseInt(r[3]))));
        }
    }

    @ParameterizedTest(name="{0}")
    @MethodSource("reminders")
    void understandsChat(String message,String task,String first,String second,int lead) {
        var r=parser.parse(ChatLanguage.reminder(NaturalVietnamese.expand(message)),NOW);
        assertThat(r.ok()).as(message).isTrue();
        assertThat(r.eventAt()).as(message).isEqualTo(first);
        assertThat(r.content()).as(message).isEqualTo(task);
        assertThat(r.remindBefore()).isEqualTo(lead==0?null:Duration.ofMinutes(lead));
        if(second.equals("-")) assertThat(r.recurrence()).isNull();
        else {
            var rule=r.recurrence();
            assertThat(rule).isNotNull();
            assertThat(Recurrence.decode(rule.encode())).isEqualTo(rule);
            assertThat(rule.afterOccurrence(r.eventAt())).as(message).isEqualTo(second);
        }
    }

    @Test void skipsMissedIntervalsWithoutDrifting() {
        var rule=Recurrence.interval(NOW,45);
        assertThat(rule.nextAfter(NOW.plusDays(18).plusMinutes(47))).isEqualTo(NOW.plusDays(18).plusMinutes(90));
        assertThat(rule.afterOccurrence(NOW.withHour(23).withMinute(30))).isEqualTo("2026-12-16T00:15");
    }

    @Test void crossesWeekAndMonthBoundaries() {
        var friday=LocalDateTime.parse("2026-12-18T19:00");
        assertThat(parser.parse("từ thứ hai đến thứ sáu 8h đi học",friday).eventAt()).isEqualTo("2026-12-21T08:00");
        var month=parser.parse("cuối mỗi tháng 19h chốt sổ",NOW).recurrence();
        assertThat(month.nextAfter(LocalDateTime.parse("2027-01-31T19:00"))).isEqualTo("2027-02-28T19:00");
        assertThat(month.nextAfter(LocalDateTime.parse("2028-01-31T19:00"))).isEqualTo("2028-02-29T19:00");
    }

    @ParameterizedTest
    @ValueSource(strings={"nhắc tôi 31/02 9h họp","ngày 32 hàng tháng chốt sổ","nhắc tôi mỗi 0 phút uống nước",
            "nhắc tôi 30/02 hằng năm 9h sinh nhật","nhắc tôi sau 0 phút họp",
            "nhắc tôi 25h mai họp","nhắc tôi 8h65 sáng mai nộp hồ sơ","nhắc tôi mỗi 15 phút nghỉ mắt nhắc trước 20 phút"})
    void invalidSchedulesAreNotSaved(String text) {
        assertThat(parser.parse(text,NOW).ok()).isFalse();
    }
}
