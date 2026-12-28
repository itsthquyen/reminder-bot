package vn.botnhacviec.language.dto;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.language.utils.LunarCalendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quy tắc lặp lại của một nhắc việc.
 * Lưu vào DB dạng chuỗi, ví dụ: {@code DAILY|07:00}, {@code WEEKLY|MO,WE,FR|18:00}, {@code MONTHLY|5|08:00},
 * {@code LUNAR|15|0|08:00} (rằm mỗi tháng âm), {@code LUNAR|12|3|08:00} (12 tháng 3 âm mỗi năm).
 */
public record Recurrence(Freq freq, Set<DayOfWeek> days, int monthDay, LocalTime time,
                         LocalDate anchor, int intervalMinutes, List<LocalTime> slots) {

    public enum Freq { DAILY, WEEKLY, MONTHLY, INTERVAL, YEARLY, LUNAR }

    public Recurrence(Freq freq, Set<DayOfWeek> days, int monthDay, LocalTime time) {
        this(freq,days,monthDay,time,null,0,List.of());
    }

    /** Giá trị monthDay của LUNAR khi lặp cả mùng 1 lẫn rằm. */
    public static final int NEW_AND_FULL_MOON = 115;

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    public Recurrence {
        days = days == null || days.isEmpty()
                ? Collections.unmodifiableSet(EnumSet.noneOf(DayOfWeek.class))
                : Collections.unmodifiableSet(EnumSet.copyOf(days));
        if (freq == Freq.WEEKLY && days.isEmpty()) {
            throw new IllegalArgumentException("WEEKLY cần ít nhất 1 ngày trong tuần");
        }
        if (freq == Freq.MONTHLY && (monthDay < 1 || monthDay > 31)) {
            throw new IllegalArgumentException("Ngày trong tháng không hợp lệ: " + monthDay);
        }
        // LUNAR: monthDay là ngày âm, intervalMinutes là tháng âm (0 = mọi tháng)
        if (freq == Freq.LUNAR && ((monthDay < 1 || monthDay > 30) && (monthDay != NEW_AND_FULL_MOON || intervalMinutes != 0)
                || intervalMinutes < 0 || intervalMinutes > 12))
            throw new IllegalArgumentException("Ngày âm lịch không hợp lệ");
        if (freq == Freq.INTERVAL && (anchor == null || intervalMinutes <= 0)
                || freq == Freq.YEARLY && anchor == null) throw new IllegalArgumentException("Thiếu mốc lặp");
        time = time.withSecond(0).withNano(0);
        slots = List.copyOf(slots);
    }

    public static Recurrence daily(LocalTime time) {
        return new Recurrence(Freq.DAILY, null, 0, time);
    }

    public static Recurrence weekly(Set<DayOfWeek> days, LocalTime time) {
        return new Recurrence(Freq.WEEKLY, days, 0, time);
    }

    public static Recurrence monthly(int day, LocalTime time) {
        return new Recurrence(Freq.MONTHLY, null, day, time);
    }

    public static Recurrence interval(LocalDateTime first, int minutes) {
        return new Recurrence(Freq.INTERVAL,null,0,first.toLocalTime(),first.toLocalDate(),minutes,List.of());
    }

    /** Lặp theo âm lịch, month = 0 là mỗi tháng. */
    public static Recurrence lunar(int day, int month, LocalTime time) {
        return new Recurrence(Freq.LUNAR, null, day, time, null, month, List.of());
    }

    public static Recurrence yearly(MonthDay date, LocalTime time) {
        return new Recurrence(Freq.YEARLY,null,0,time,date.atYear(2000),0,List.of());
    }

    public static Recurrence dailyAt(List<LocalTime> values) {
        var sorted=values.stream().map(t->t.withSecond(0).withNano(0)).distinct().sorted().toList();
        if(sorted.size()==1) return daily(sorted.getFirst());
        return new Recurrence(Freq.DAILY,null,0,sorted.getFirst(),null,0,sorted);
    }

    public Recurrence changeTime(LocalTime oldTime,LocalTime value) {
        if(!slots.isEmpty()) return dailyAt(slots.stream().map(t->t.equals(oldTime)?value:t).toList());
        return new Recurrence(freq,days,monthDay,value,anchor,intervalMinutes,List.of());
    }

    /** A one-off time edit must not send the regular slot again on the same day. */
    public LocalDateTime afterOccurrence(LocalDateTime event) {
        return nextAfter(freq == Freq.INTERVAL || !slots.isEmpty() ? event : event.toLocalDate().atTime(LocalTime.MAX));
    }

    /** Lần xảy ra kế tiếp, <b>sau hẳn</b> thời điểm {@code after} (giờ địa phương của người dùng). */
    public LocalDateTime nextAfter(LocalDateTime after) {
        LocalDate start = after.toLocalDate();
        switch (freq) {
            case INTERVAL -> {
                LocalDateTime first=anchor.atTime(time);
                if (after.isBefore(first)) return first;
                long elapsed=ChronoUnit.MINUTES.between(first,after);
                return first.plusMinutes((elapsed / intervalMinutes + 1) * intervalMinutes);
            }
            case LUNAR -> {
                LocalDateTime c = lunarDate(start).atTime(time);
                return c.isAfter(after) ? c : lunarDate(start.plusDays(1)).atTime(time);
            }
            case YEARLY -> {
                var date=MonthDay.from(anchor);
                var candidate=date.atYear(start.getYear()).atTime(time);
                return candidate.isAfter(after) ? candidate : date.atYear(start.getYear()+1).atTime(time);
            }
            case DAILY -> {
                for(var slot:slots) {
                    if(slot.isAfter(after.toLocalTime())) return start.atTime(slot);
                }
                LocalDateTime c = start.atTime(time);
                return c.isAfter(after) ? c : c.plusDays(1);
            }
            case WEEKLY -> {
                for (int i = 0; i <= 7; i++) {
                    LocalDate d = start.plusDays(i);
                    if (days.contains(d.getDayOfWeek())) {
                        LocalDateTime c = d.atTime(time);
                        if (c.isAfter(after)) {
                            return c;
                        }
                    }
                }
                throw new IllegalStateException("Không tìm được ngày kế tiếp");
            }
            case MONTHLY -> {
                YearMonth ym = YearMonth.from(start);
                for (int i = 0; i < 3; i++) {
                    YearMonth m = ym.plusMonths(i);
                    // Tháng không có ngày 31 (hoặc 29, 30) thì dùng ngày cuối tháng
                    LocalDateTime c = m.atDay(Math.min(monthDay, m.lengthOfMonth())).atTime(time);
                    if (c.isAfter(after)) {
                        return c;
                    }
                }
                throw new IllegalStateException("Không tìm được tháng kế tiếp");
            }
            default -> throw new IllegalStateException();
        }
    }

    private LocalDate lunarDate(LocalDate from) {
        if (monthDay != NEW_AND_FULL_MOON) return LunarCalendar.onOrAfter(monthDay, intervalMinutes, from);
        LocalDate first = LunarCalendar.onOrAfter(1, 0, from), full = LunarCalendar.onOrAfter(15, 0, from);
        return first.isBefore(full) ? first : full;
    }

    public String encode() {
        return switch (freq) {
            case DAILY -> "DAILY|" + (slots.isEmpty()?time.format(HM):slots.stream().map(t->t.format(HM)).collect(Collectors.joining(",")));
            case WEEKLY -> "WEEKLY|" + days.stream().map(Recurrence::code).collect(Collectors.joining(",")) + "|" + time.format(HM);
            case MONTHLY -> "MONTHLY|" + monthDay + "|" + time.format(HM);
            case INTERVAL -> "INTERVAL|" + intervalMinutes + "|" + anchor + "|" + time.format(HM);
            case LUNAR -> "LUNAR|" + (monthDay == NEW_AND_FULL_MOON ? "1,15" : monthDay) + "|" + intervalMinutes + "|" + time.format(HM);
            case YEARLY -> "YEARLY|" + MonthDay.from(anchor) + "|" + time.format(HM);
        };
    }

    public static Recurrence decode(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String[] p = s.split("\\|");
        return switch (Freq.valueOf(p[0])) {
            case DAILY -> dailyAt(Arrays.stream(p[1].split(",")).map(t->LocalTime.parse(t,HM)).toList());
            case WEEKLY -> {
                EnumSet<DayOfWeek> set = EnumSet.noneOf(DayOfWeek.class);
                for (String c : p[1].split(",")) {
                    set.add(fromCode(c));
                }
                yield weekly(set, LocalTime.parse(p[2], HM));
            }
            case MONTHLY -> monthly(Integer.parseInt(p[1]), LocalTime.parse(p[2], HM));
            case INTERVAL -> interval(LocalDate.parse(p[2]).atTime(LocalTime.parse(p[3],HM)),Integer.parseInt(p[1]));
            case LUNAR -> lunar(p[1].equals("1,15") ? NEW_AND_FULL_MOON : Integer.parseInt(p[1]), Integer.parseInt(p[2]), LocalTime.parse(p[3], HM));
            case YEARLY -> yearly(MonthDay.parse(p[1]),LocalTime.parse(p[2],HM));
        };
    }

    /** Mô tả tiếng Việt, ví dụ "thứ 2, 4, 6 hằng tuần lúc 18:00". */
    public String describe() {
        String t = "lúc " + time.format(HM);
        return switch (freq) {
            case DAILY -> "mỗi ngày " + (slots.isEmpty()?t:"lúc "+slots.stream().map(s->s.format(HM)).collect(Collectors.joining(", ")));
            case WEEKLY -> {
                if (days.size() == 7) {
                    yield "mỗi ngày " + t;
                }
                String list = days.stream().map(Recurrence::dayName).collect(Collectors.joining(", "));
                yield list + " hằng tuần " + t;
            }
            case MONTHLY -> (monthDay == 31 ? "ngày cuối tháng " : "ngày " + monthDay + " hằng tháng ") + t;
            case LUNAR -> (monthDay == NEW_AND_FULL_MOON ? "mùng 1 và rằm" : monthDay == 15 ? "rằm" : (monthDay <= 10 ? "mùng " : "ngày ") + monthDay)
                    + (intervalMinutes == 0 ? " âm lịch hằng tháng "
                            : " tháng " + (intervalMinutes == 1 ? "Giêng" : intervalMinutes == 12 ? "Chạp" : intervalMinutes)
                            + " âm lịch hằng năm ") + t;
            case YEARLY -> "ngày " + anchor.format(DateTimeFormatter.ofPattern("dd/MM")) + " hằng năm " + t;
            case INTERVAL -> {
                if (intervalMinutes % TimeUnits.MINUTES_PER_WEEK == 0) yield "mỗi " + intervalMinutes/TimeUnits.MINUTES_PER_WEEK + " tuần " + t;
                if (intervalMinutes % TimeUnits.MINUTES_PER_DAY == 0) yield "mỗi " + intervalMinutes/TimeUnits.MINUTES_PER_DAY + " ngày " + t;
                if (intervalMinutes % TimeUnits.MINUTES_PER_HOUR == 0) yield "mỗi " + intervalMinutes/TimeUnits.MINUTES_PER_HOUR + " giờ";
                yield "mỗi " + intervalMinutes + " phút";
            }
        };
    }

    /** "thứ 2" … "thứ 7", "Chủ nhật". */
    public static String dayName(DayOfWeek d) {
        return d == DayOfWeek.SUNDAY ? "Chủ nhật" : "thứ " + (d.getValue() + 1);
    }

    private static String code(DayOfWeek d) {
        return d.name().substring(0, 2);
    }

    private static DayOfWeek fromCode(String c) {
        for (DayOfWeek d : DayOfWeek.values()) {
            if (d.name().startsWith(c)) {
                return d;
            }
        }
        throw new IllegalArgumentException("Mã ngày không hợp lệ: " + c);
    }
}
