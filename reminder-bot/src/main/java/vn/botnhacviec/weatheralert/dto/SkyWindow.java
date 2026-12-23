package vn.botnhacviec.weatheralert.dto;

import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Các giờ dự báo trong một khoảng. */
public record SkyWindow(List<HourForecast> hours) {

    public static SkyWindow of(List<HourForecast> all, LocalDateTime from, LocalDateTime until) {
        return new SkyWindow(all.stream().filter(h -> !h.at().isBefore(from) && h.at().isBefore(until)).toList());
    }

    public boolean empty() {
        return hours.isEmpty();
    }

    public int rainChance() {
        return hours.stream().mapToInt(HourForecast::rainChance).max().orElse(0);
    }

    public double rainAmount() {
        return hours.stream().mapToDouble(HourForecast::rainAmount).max().orElse(0);
    }

    public double hottest() {
        return hours.stream().mapToDouble(HourForecast::temperature).max().orElse(0);
    }

    public double coldest() {
        return hours.stream().mapToDouble(HourForecast::temperature).min().orElse(0);
    }

    public double wind() {
        return hours.stream().mapToDouble(HourForecast::wind).max().orElse(0);
    }

    public boolean heavy() {
        return rainAmount() >= WeatherAlertConstants.HEAVY_RAIN_MM;
    }

    public static boolean wet(HourForecast hour) {
        return hour.rainChance() >= WeatherAlertConstants.RAIN_PERCENT;
    }

    /** Đợt mưa đầu tiên trong khoảng. */
    public Optional<Spell> firstRain() {
        LocalDateTime from = null;
        LocalDateTime last = null;
        for (var h : hours) {
            if (wet(h)) {
                if (from == null) from = h.at();
                last = h.at();
            } else if (from != null) break;
        }
        return from == null ? Optional.empty() : Optional.of(new Spell(from, last.plusHours(1)));
    }

    /** Một đợt mưa liền nhau. */
    public record Spell(LocalDateTime from, LocalDateTime until) {
    }
}
