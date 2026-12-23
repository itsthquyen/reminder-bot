package vn.botnhacviec.insight.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** Khoảng ngày [from, until) và khoảng để so sánh cùng độ dài. */
public record Period(LocalDate from, LocalDate until, LocalDate previousFrom, LocalDate previousUntil) {

    /** Từ đầu tháng tới hôm nay, so với cùng số ngày của tháng cách đó months tháng. */
    public static Period monthToDate(LocalDate today, int months) {
        LocalDate first = today.withDayOfMonth(1);
        LocalDate before = first.minusMonths(months);
        return new Period(first, today.plusDays(1), before, before.withDayOfMonth(Math.min(today.getDayOfMonth(), before.lengthOfMonth())).plusDays(1));
    }

    /** Từ thứ Hai tới hôm nay, so với cùng số ngày của tuần trước. */
    public static Period weekToDate(LocalDate today) {
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        return new Period(monday, today.plusDays(1), monday.minusWeeks(1), today.plusDays(1).minusWeeks(1));
    }
}
