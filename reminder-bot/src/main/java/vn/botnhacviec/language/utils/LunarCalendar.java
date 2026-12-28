package vn.botnhacviec.language.utils;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Âm lịch Việt Nam: tháng bắt đầu vào ngày có trăng non theo giờ Hà Nội (UTC+7), tháng 11 chứa đông chí.
 * Không dùng lịch âm có sẵn của thư viện vì tính theo giờ Bắc Kinh, có năm lệch một ngày (Tết 2007, 1985).
 * Công thức trăng non và kinh độ mặt trời: Meeus, Astronomical Algorithms.
 */
public final class LunarCalendar {
    private LunarCalendar() {}
    private static final double MONTH = 29.530588861;

    private static double sin(double degrees) { return Math.sin(Math.toRadians(degrees)); }

    /** Ngày dương (giờ Hà Nội) có trăng non thứ k tính từ tháng 1/2000. */
    private static LocalDate newMoon(int k) {
        double t = k / 1236.85, e = 1 - .002516 * t - .0000074 * t * t;
        double sun = 2.5534 + 29.1053567 * k, moon = 201.5643 + 385.81693528 * k + .0107582 * t * t;
        double lat = 160.7108 + 390.67050284 * k - .0016118 * t * t, node = 124.7746 - 1.56375588 * k;
        double jd = 2451550.09766 + MONTH * k + .00015437 * t * t
                - .4072 * sin(moon) + .17241 * e * sin(sun) + .01608 * sin(2 * moon) + .01039 * sin(2 * lat)
                + .00739 * e * sin(moon - sun) - .00514 * e * sin(moon + sun) + .00208 * e * e * sin(2 * sun)
                - .00111 * sin(moon - 2 * lat) - .00057 * sin(moon + 2 * lat) + .00056 * e * sin(2 * moon + sun)
                - .00042 * sin(3 * moon) + .00042 * e * sin(sun + 2 * lat) + .00038 * e * sin(sun - 2 * lat)
                - .00024 * e * sin(2 * moon - sun) - .00017 * sin(node);
        // Giờ thiên văn sớm hơn giờ quốc tế khoảng 70 giây ở thời hiện đại
        return LocalDate.ofEpochDay((long) Math.floor(jd - 2440587.5 + 7 / 24.0 - 70 / 86400.0));
    }

    /** Cung hoàng đạo (0–11) của mặt trời lúc 0 giờ Hà Nội ngày d. Cung 9 bắt đầu từ đông chí. */
    private static int sector(LocalDate d) {
        double t = (d.toEpochDay() - 7 / 24.0 + 2440587.5 - 2451545) / 36525;
        double m = 357.52910 + 35999.05030 * t;
        double longitude = 280.46645 + 36000.76983 * t + (1.914600 - .004817 * t) * sin(m)
                + .019993 * sin(2 * m) + .00029 * sin(3 * m) - .00569 - .00478 * sin(125.04 - 1934.136 * t);
        return (int) Math.floor(((longitude % 360) + 360) % 360 / 30);
    }

    private static int moonIndex(LocalDate d) {
        int k = (int) Math.floor((d.toEpochDay() + 2440587.5 - 2451550.1) / MONTH) + 1;
        while (newMoon(k).isAfter(d)) k--;
        return k;
    }

    /** Chỉ số trăng non mở đầu tháng 11 âm của năm dương y. */
    private static int eleventh(int y) {
        int k = moonIndex(LocalDate.of(y, 12, 31));
        return sector(newMoon(k)) >= 9 ? k - 1 : k;
    }

    /** Tháng thứ mấy sau tháng 11 là tháng nhuận, 0 nếu năm không nhuận. */
    private static int leapOffset(int start, int end) {
        if (end - start < 13) return 0;
        for (int i = 1; i < 13; i++)
            if (sector(newMoon(start + i)) == sector(newMoon(start + i + 1))) return i;
        return 0;
    }

    /** Số ngày của tháng âm (không nhuận), 29 hoặc 30. */
    public static int length(int month, int year) {
        int k = index(month, year);
        return (int) (newMoon(k + 1).toEpochDay() - newMoon(k).toEpochDay());
    }

    private static int index(int month, int year) {
        int base = month < 11 ? year - 1 : year;
        int start = eleventh(base), offset = (month + 1) % 12, leap = leapOffset(start, eleventh(base + 1));
        return start + offset + (leap > 0 && offset >= leap ? 1 : 0);
    }

    /** Đổi ngày âm (tháng không nhuận) sang dương. Trống nếu tháng đó không có ngày này. */
    public static Optional<LocalDate> toSolar(int day, int month, int year) {
        if (day < 1 || month < 1 || month > 12 || day > length(month, year)) return Optional.empty();
        return Optional.of(newMoon(index(month, year)).plusDays(day - 1));
    }

    /** Lần gần nhất từ hôm nay trở đi của một ngày âm trong năm. Trống nếu lần gần nhất không có ngày đó. */
    public static Optional<LocalDate> next(int day, int month, LocalDate today) {
        if (month < 1 || month > 12 || day < 1 || day > 30) return Optional.empty();
        for (int year = today.getYear() - 1; year <= today.getYear() + 1; year++) {
            LocalDate end = newMoon(index(month, year) + 1).minusDays(1);
            if (end.isBefore(today)) continue;
            var date = toSolar(day, month, year);
            if (date.isEmpty() || !date.get().isBefore(today)) return date;
        }
        return Optional.empty();
    }

    public record Day(int day, int month, boolean leap) {}

    /** Đổi ngày dương sang ngày âm. */
    public static Day fromSolar(LocalDate d) {
        int k = moonIndex(d), base = eleventh(d.getYear()) <= k ? d.getYear() : d.getYear() - 1;
        int start = eleventh(base), leap = leapOffset(start, eleventh(base + 1)), offset = k - start;
        return new Day((int) (d.toEpochDay() - newMoon(k).toEpochDay()) + 1, (offset - (leap > 0 && offset >= leap ? 1 : 0) + 10) % 12 + 1,
                leap > 0 && offset == leap);
    }

    private static LocalDate at(int k, int day) {
        LocalDate first = newMoon(k);
        return first.plusDays(Math.min(day, newMoon(k + 1).toEpochDay() - first.toEpochDay()) - 1);
    }

    /** Ngày dương đầu tiên từ {@code from} ứng với ngày âm này. Tháng thiếu thì lấy ngày 29. month = 0 là mọi tháng. */
    public static LocalDate onOrAfter(int day, int month, LocalDate from) {
        if (month == 0) {
            int k = moonIndex(from);
            while (at(k, day).isBefore(from)) k++;
            return at(k, day);
        }
        int year = from.getYear() - 1;
        while (at(index(month, year), day).isBefore(from)) year++;
        return at(index(month, year), day);
    }

    /** Lần gần nhất của một ngày âm bất kỳ tháng nào, ví dụ rằm hoặc mùng 1. */
    public static LocalDate nextMonthly(int day, LocalDate today) {
        int k = moonIndex(today);
        LocalDate date = newMoon(k).plusDays(day - 1);
        return date.isBefore(today) ? newMoon(k + 1).plusDays(day - 1) : date;
    }
}
