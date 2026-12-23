package vn.botnhacviec.timetable.dto;

import vn.botnhacviec.timetable.constants.SlotKind;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Một buổi cụ thể vào một ngày. slotId là 0 nếu là buổi học bù không thuộc lịch cố định. */
public record ClassTime(long slotId, SlotKind kind, String title, LocalDate day, LocalTime at, String place, String note, int beforeMinutes) {

    public LocalDateTime start() {
        return day.atTime(at);
    }
}
