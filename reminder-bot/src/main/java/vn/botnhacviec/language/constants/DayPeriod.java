package vn.botnhacviec.language.constants;

import java.time.LocalTime;

/** Buổi trong ngày và giờ mặc định khi câu chỉ nêu buổi. */
public enum DayPeriod {
    SANG(LocalTime.of(8, 0)), TRUA(LocalTime.of(12, 0)), CHIEU(LocalTime.of(14, 0)),
    TOI(LocalTime.of(20, 0)), DEM(LocalTime.of(22, 0));

    public final LocalTime defaultTime;

    DayPeriod(LocalTime t) {
        this.defaultTime = t;
    }

    public static DayPeriod of(String folded) {
        return switch (folded) {
            case "sang" -> SANG;
            case "trua" -> TRUA;
            case "chieu" -> CHIEU;
            case "toi" -> TOI;
            case "dem", "khuya" -> DEM;
            default -> null;
        };
    }
}
