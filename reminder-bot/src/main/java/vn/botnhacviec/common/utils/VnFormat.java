package vn.botnhacviec.common.utils;

import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.constants.VnFormatMessages;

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
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern(DateFormats.DAY);

    private VnFormat() {
    }

    public static String dayName(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> VnFormatMessages.THU_HAI;
            case TUESDAY -> VnFormatMessages.THU_BA;
            case WEDNESDAY -> VnFormatMessages.THU_TU;
            case THURSDAY -> VnFormatMessages.THU_NAM;
            case FRIDAY -> VnFormatMessages.THU_SAU;
            case SATURDAY -> VnFormatMessages.THU_BAY;
            case SUNDAY -> VnFormatMessages.CHU_NHAT;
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
            case 0 -> VnFormatMessages.HOM_NAY;
            case 1 -> VnFormatMessages.NGAY_MAI;
            case 2 -> VnFormatMessages.NGAY_KIA;
            default -> null;
        };
        return rel == null ? s : s + " (" + rel + ")";
    }

    /** "30/12". */
    public static String dayMonth(LocalDate day) {
        return day.format(DM);
    }

    /** "1 ngày", "2 giờ", "30 phút", "1 giờ 30 phút". */
    public static String duration(long minutes) {
        if (minutes % TimeUnits.MINUTES_PER_DAY == 0) {
            return VnFormatMessages.NGAY.formatted(minutes / TimeUnits.MINUTES_PER_DAY);
        }
        long h = minutes / TimeUnits.MINUTES_PER_HOUR;
        long m = minutes % TimeUnits.MINUTES_PER_HOUR;
        if (h == 0) {
            return VnFormatMessages.PHUT.formatted(m);
        }
        return m == 0 ? VnFormatMessages.GIO.formatted(h) : VnFormatMessages.GIO_PHUT.formatted(h, m);
    }
}
