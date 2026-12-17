package vn.botnhacviec.parser;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quy tắc lặp lại của một nhắc việc.
 * Lưu vào DB dạng chuỗi, ví dụ: {@code DAILY|07:00}, {@code WEEKLY|MO,WE,FR|18:00}, {@code MONTHLY|5|08:00}.
 */
public record Recurrence(Freq freq, Set<DayOfWeek> days, int monthDay, LocalTime time) {

    public enum Freq { DAILY, WEEKLY, MONTHLY }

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
        time = time.withSecond(0).withNano(0);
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

    /** Lần xảy ra kế tiếp, <b>sau hẳn</b> thời điểm {@code after} (giờ địa phương của người dùng). */
    public LocalDateTime nextAfter(LocalDateTime after) {
        LocalDate start = after.toLocalDate();
        switch (freq) {
            case DAILY -> {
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

    public String encode() {
        return switch (freq) {
            case DAILY -> "DAILY|" + time.format(HM);
            case WEEKLY -> "WEEKLY|" + days.stream().map(Recurrence::code).collect(Collectors.joining(",")) + "|" + time.format(HM);
            case MONTHLY -> "MONTHLY|" + monthDay + "|" + time.format(HM);
        };
    }

    public static Recurrence decode(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String[] p = s.split("\\|");
        return switch (Freq.valueOf(p[0])) {
            case DAILY -> daily(LocalTime.parse(p[1], HM));
            case WEEKLY -> {
                EnumSet<DayOfWeek> set = EnumSet.noneOf(DayOfWeek.class);
                for (String c : p[1].split(",")) {
                    set.add(fromCode(c));
                }
                yield weekly(set, LocalTime.parse(p[2], HM));
            }
            case MONTHLY -> monthly(Integer.parseInt(p[1]), LocalTime.parse(p[2], HM));
        };
    }

    /** Mô tả tiếng Việt, ví dụ "thứ 2, 4, 6 hằng tuần lúc 18:00". */
    public String describe() {
        String t = "lúc " + time.format(HM);
        return switch (freq) {
            case DAILY -> "mỗi ngày " + t;
            case WEEKLY -> {
                if (days.size() == 7) {
                    yield "mỗi ngày " + t;
                }
                String list = days.stream().map(Recurrence::dayName).collect(Collectors.joining(", "));
                yield list + " hằng tuần " + t;
            }
            case MONTHLY -> "ngày " + monthDay + " hằng tháng " + t;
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
