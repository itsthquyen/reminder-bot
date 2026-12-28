package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.DayPeriod;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;

/** Quy tắc đổi giờ, ngày và khoảng thời gian đã tách khỏi câu. */
public final class ClockRules {

    private ClockRules() {
    }

    /** Đổi giờ theo buổi. Trả về {giờ, số ngày cộng thêm}. */
    public static int[] adjust(int h, DayPeriod p) {
        int shift = 0;
        if (p == null) {
            if (h >= 1 && h <= 5) {
                // “3h họp” thường là 15h
                h += 12;
            }
        } else {
            switch (p) {
                case SANG -> {
                    if (h == 12) {
                        h = 0;
                    }
                }
                case TRUA -> {
                    if (h >= 1 && h <= 4) {
                        h += 12;
                    }
                }
                case CHIEU -> {
                    if (h >= 1 && h <= 11) {
                        h += 12;
                    }
                }
                case TOI -> {
                    if (h >= 5 && h <= 11) {
                        h += 12;
                    } else if (h == 12) {
                        h = 0;
                        shift = 1;
                    }
                }
                case DEM -> {
                    if (h >= 7 && h <= 11) {
                        h += 12;
                    } else if (h == 12) {
                        h = 0;
                        shift = 1;
                    }
                }
            }
        }
        return new int[]{h, shift};
    }

    public static boolean validHm(String h, String m) {
        int hh = Integer.parseInt(h);
        int mm = Integer.parseInt(m);
        return hh >= 0 && hh <= 23 && mm >= 0 && mm <= 59;
    }

    public static Duration toDuration(int n, String unit) {
        return switch (unit) {
            case "phut", "p" -> Duration.ofMinutes(n);
            case "tieng", "gio", "h" -> Duration.ofHours(n);
            case "ngay" -> Duration.ofDays(n);
            case "tuan" -> Duration.ofDays(7L * n);
            default -> throw new IllegalArgumentException(unit);
        };
    }

    public static LocalDate safeDate(int y, int m, int d) {
        try {
            return LocalDate.of(y, m, d);
        } catch (DateTimeException e) {
            return null;
        }
    }
}
