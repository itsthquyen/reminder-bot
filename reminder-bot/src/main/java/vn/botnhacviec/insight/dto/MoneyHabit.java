package vn.botnhacviec.insight.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** Lựa chọn nhắc ghi thu chi cuối ngày của một người. */
public record MoneyHabit(long userId, boolean on, LocalTime at, LocalDate lastOn, int ignored, LocalDate invitedOn) {
}
