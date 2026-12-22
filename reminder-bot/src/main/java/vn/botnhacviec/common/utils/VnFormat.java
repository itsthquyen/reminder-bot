package vn.botnhacviec.common.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** Định dạng ngày giờ kiểu Việt Nam. */
public final class VnFormat {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VnFormat() {
    }

    public static String dayName(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> "Thứ Hai";
            case TUESDAY -> "Thứ Ba";
            case WEDNESDAY -> "Thứ Tư";
            case THURSDAY -> "Thứ Năm";
            case FRIDAY -> "Thứ Sáu";
            case SATURDAY -> "Thứ Bảy";
            case SUNDAY -> "Chủ Nhật";
        };
    }

    public static String time(LocalTime t) {
        return t.format(HM);
    }

    /** "08:00 · Thứ Tư 16/12 (ngày mai)". Năm chỉ hiện khi khác năm hiện tại. */
    public static String when(LocalDateTime at, LocalDate today) {
        LocalDate d = at.toLocalDate();
        String date = d.getYear() == today.getYear() ? d.format(DM) : d.format(DMY);
        String s = at.format(HM) + " · " + dayName(d.getDayOfWeek()) + " " + date;
        long diff = ChronoUnit.DAYS.between(today, d);
        String rel = switch ((int) Math.max(-1, Math.min(diff, 3))) {
            case 0 -> "hôm nay";
            case 1 -> "ngày mai";
            case 2 -> "ngày kia";
            default -> null;
        };
        return rel == null ? s : s + " (" + rel + ")";
    }

    /** "1 ngày", "2 giờ", "30 phút", "1 giờ 30 phút". */
    public static String duration(long minutes) {
        if (minutes % (24 * 60) == 0) {
            return minutes / (24 * 60) + " ngày";
        }
        long h = minutes / 60;
        long m = minutes % 60;
        if (h == 0) {
            return m + " phút";
        }
        return m == 0 ? h + " giờ" : h + " giờ " + m + " phút";
    }
}
