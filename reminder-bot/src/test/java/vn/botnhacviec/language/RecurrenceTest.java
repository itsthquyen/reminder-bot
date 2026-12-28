package vn.botnhacviec.language;

import org.junit.jupiter.api.Test;
import vn.botnhacviec.language.dto.Recurrence;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

class RecurrenceTest {

    @Test
    void encodeDecodeRoundTrip() {
        for (Recurrence r : new Recurrence[]{
                Recurrence.daily(LocalTime.of(7, 0)),
                Recurrence.weekly(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(18, 30)),
                Recurrence.monthly(31, LocalTime.of(8, 0))}) {
            assertThat(Recurrence.decode(r.encode())).isEqualTo(r);
        }
        assertThat(Recurrence.decode(null)).isNull();
    }

    @Test
    void dailyNextAfter() {
        Recurrence r = Recurrence.daily(LocalTime.of(7, 0));
        assertThat(r.nextAfter(LocalDateTime.parse("2026-12-15T06:59"))).isEqualTo("2026-12-15T07:00");
        assertThat(r.nextAfter(LocalDateTime.parse("2026-12-15T07:00"))).isEqualTo("2026-12-16T07:00");
    }

    @Test
    void weeklyNextAfterWrapsWeek() {
        Recurrence r = Recurrence.weekly(EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(9, 0));
        // Thứ Hai 21/12 lúc 9:00 → lần sau là Thứ Hai 28/12
        assertThat(r.nextAfter(LocalDateTime.parse("2026-12-21T09:00"))).isEqualTo("2026-12-28T09:00");
        assertThat(r.nextAfter(LocalDateTime.parse("2026-12-21T08:00"))).isEqualTo("2026-12-21T09:00");
    }

    @Test
    void monthlyClampsToEndOfMonth() {
        Recurrence r = Recurrence.monthly(31, LocalTime.of(8, 0));
        assertThat(r.nextAfter(LocalDateTime.parse("2027-01-31T09:00"))).isEqualTo("2027-02-28T08:00");
        assertThat(r.nextAfter(LocalDateTime.parse("2027-02-28T09:00"))).isEqualTo("2027-03-31T08:00");
    }

    @Test
    void describesInVietnamese() {
        assertThat(Recurrence.daily(LocalTime.of(7, 0)).describe()).isEqualTo("mỗi ngày lúc 07:00");
        assertThat(Recurrence.weekly(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0)).describe())
                .isEqualTo("thứ 2, Chủ nhật hằng tuần lúc 09:00");
        assertThat(Recurrence.monthly(5, LocalTime.of(8, 0)).describe()).isEqualTo("ngày 5 hằng tháng lúc 08:00");
    }
}
