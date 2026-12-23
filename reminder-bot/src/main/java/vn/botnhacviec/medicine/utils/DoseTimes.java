package vn.botnhacviec.medicine.utils;

import vn.botnhacviec.medicine.constants.MedicineConstants;
import vn.botnhacviec.medicine.constants.MedicinePatterns;

import java.time.LocalTime;
import java.util.List;
import java.util.TreeSet;

/** Đọc giờ uống: “8h và 20h”, “sáng 7h tối 9h”, “buổi tối”. */
public final class DoseTimes {

    private DoseTimes() {
    }

    /** Các giờ có trong câu đã bỏ dấu, tăng dần. Rỗng nếu không nói giờ. */
    public static List<LocalTime> parse(String folded) {
        var times = new TreeSet<LocalTime>();
        var clock = MedicinePatterns.CLOCK.matcher(folded);
        while (clock.find()) {
            int hour = Integer.parseInt(clock.group(2));
            String part = clock.group(1) != null ? clock.group(1) : clock.group(4);
            if (part != null && hour < 12 && (part.equals("chieu") || part.equals("toi") || part.equals("dem"))) hour += 12;
            int minute = clock.group(3) == null ? 0 : clock.group(3).equals("ruoi") ? 30 : Integer.parseInt(clock.group(3));
            if (hour < 24 && minute < 60) times.add(LocalTime.of(hour, minute));
        }
        if (!times.isEmpty()) return List.copyOf(times);
        var part = MedicinePatterns.PART_OF_DAY.matcher(folded);
        while (part.find()) times.add(usual(part.group(1)));
        return List.copyOf(times);
    }

    public static LocalTime usual(String part) {
        return switch (part) {
            case "sang" -> MedicineConstants.MORNING;
            case "trua" -> MedicineConstants.NOON;
            case "chieu" -> MedicineConstants.AFTERNOON;
            default -> MedicineConstants.EVENING;
        };
    }

    /** sang, trua, chieu hoặc toi. */
    public static String partOf(LocalTime time) {
        int hour = time.getHour();
        if (hour < MedicineConstants.NOON_FROM) return "sang";
        return hour < MedicineConstants.AFTERNOON_FROM ? "trua" : hour < MedicineConstants.EVENING_FROM ? "chieu" : "toi";
    }
}
