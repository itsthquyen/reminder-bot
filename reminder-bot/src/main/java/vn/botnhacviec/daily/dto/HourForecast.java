package vn.botnhacviec.daily.dto;

import java.time.LocalDateTime;

/** Dự báo một giờ: nhiệt độ °C, khả năng mưa %, lượng mưa mm, gió km/h. */
public record HourForecast(LocalDateTime at, double temperature, int rainChance, double rainAmount, double wind) {
}
