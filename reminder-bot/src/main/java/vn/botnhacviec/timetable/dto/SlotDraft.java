package vn.botnhacviec.timetable.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/** Một môn đọc được từ câu: “Toán 2-4-6 7h30 phòng A2”. */
public record SlotDraft(String title, List<DayOfWeek> days, LocalTime at, String place) {
}
