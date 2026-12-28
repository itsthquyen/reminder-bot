package vn.botnhacviec.weatheralert.utils;

import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.weatheralert.constants.WeatherAlertMessages;
import vn.botnhacviec.weatheralert.domain.WeatherRule;
import vn.botnhacviec.weatheralert.dto.SkyWindow;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Lời văn của lời nhắc theo thời tiết. */
public final class WeatherRuleView {

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private WeatherRuleView() {
    }

    public static String condition(WeatherRule rule) {
        return (switch (rule.getKind()) {
            case RAIN -> WeatherAlertMessages.RAIN;
            case DRY -> WeatherAlertMessages.DRY;
            case HEAT -> WeatherAlertMessages.HEAT;
            case COLD -> WeatherAlertMessages.COLD;
            case WIND -> WeatherAlertMessages.WIND;
        }).formatted(rule.getThreshold());
    }

    public static String describe(WeatherRule rule) {
        String at = VnFormat.time(rule.getCheckAt());
        String when = rule.getOnDay() != null ? (rule.isEveningBefore() ? WeatherAlertMessages.WHEN_DAY_EVENING
                : WeatherAlertMessages.WHEN_DAY).formatted(DAY.format(rule.getOnDay()), at)
                : (rule.isEveningBefore() ? WeatherAlertMessages.WHEN_EVENING : rule.isWeekdaysOnly() ? WeatherAlertMessages.WHEN_WEEKDAYS
                        : WeatherAlertMessages.WHEN_DAILY).formatted(at);
        if (rule.getUntilOn() != null) when += WeatherAlertMessages.UNTIL.formatted(DAY.format(rule.getUntilOn()));
        String action = rule.getAction() + (rule.getNote() == null ? "" : WeatherAlertMessages.RULE_NOTE.formatted(rule.getNote()));
        return WeatherAlertMessages.RULE.formatted(when, condition(rule), action,
                (rule.isNextDayIfNot() ? WeatherAlertMessages.ELSE_NEXT : "") + (rule.isTellIfNot() ? WeatherAlertMessages.TELL : ""));
    }

    public static String day(LocalDate day, LocalDate today) {
        return day.equals(today) ? WeatherAlertMessages.TODAY : day.equals(today.plusDays(1)) ? WeatherAlertMessages.TOMORROW
                : VnFormat.dayName(day.getDayOfWeek()) + " " + DAY.format(day);
    }

    public static String fired(WeatherRule rule, SkyWindow sky, LocalDate target, LocalDate today, String place) {
        String day = day(target, today);
        String spell = sky.firstRain().map(s -> WeatherAlertMessages.FIRED_SPELL.formatted(s.from().getHour(), s.until().getHour())).orElse("");
        return switch (rule.getKind()) {
            case RAIN -> WeatherAlertMessages.FIRED_RAIN.formatted(day, place, sky.rainChance(), spell, rule.getAction());
            case DRY -> WeatherAlertMessages.FIRED_DRY.formatted(day, place, sky.rainChance(), rule.getAction());
            case HEAT -> WeatherAlertMessages.FIRED_HEAT.formatted(day, place, Math.round(sky.hottest()), rule.getAction());
            case COLD -> WeatherAlertMessages.FIRED_COLD.formatted(day, place, Math.round(sky.coldest()), rule.getAction());
            case WIND -> WeatherAlertMessages.FIRED_WIND.formatted(day, place, Math.round(sky.wind()), rule.getAction());
        };
    }

    public static String calm(WeatherRule rule, SkyWindow sky, LocalDate target, LocalDate today, String place) {
        return WeatherAlertMessages.NOT_FIRED.formatted(day(target, today), place, sky.rainChance(), Math.round(sky.coldest()),
                Math.round(sky.hottest()), rule.getAction());
    }

    public static String moved(WeatherRule rule, SkyWindow sky, LocalDate target, LocalDate today) {
        return WeatherAlertMessages.MOVED.formatted(day(target, today), rule.getAction(), sky.rainChance());
    }
}
