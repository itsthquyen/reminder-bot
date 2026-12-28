package vn.botnhacviec.weatheralert.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.service.ForecastService;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.weatheralert.constants.WeatherAlertCodes;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;
import vn.botnhacviec.weatheralert.constants.WeatherAlertMessages;
import vn.botnhacviec.weatheralert.constants.WeatherAlertWords;
import vn.botnhacviec.weatheralert.constants.WeatherKind;
import vn.botnhacviec.weatheralert.domain.RainAlertTime;
import vn.botnhacviec.weatheralert.dto.SkyWindow;
import vn.botnhacviec.weatheralert.service.RainAlertService;
import vn.botnhacviec.weatheralert.service.RainQuestionReader;
import vn.botnhacviec.weatheralert.utils.WeatherRuleView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import static vn.botnhacviec.weatheralert.constants.WeatherAlertPatterns.*;

@Service
public class RainQuestionReaderImpl implements RainQuestionReader {

    private final RainAlertService alerts;
    private final ForecastService forecasts;

    public RainQuestionReaderImpl(RainAlertService alerts, ForecastService forecasts) {
        this.alerts = alerts;
        this.forecasts = forecasts;
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context) {
        String said = message.folded();
        String field = RAIN_END.matcher(said).matches() ? "rain_end" : INTENSITY.matcher(said).matches() ? "intensity"
                : DRY_WINDOW.matcher(said).matches() ? "dry_window"
                : ADVICE.matcher(said).matches() ? "advice" : TEMPERATURE.matcher(said).matches() ? "temperature" : null;
        boolean sameDay = SAME_DAY_FORECAST.matcher(said).matches();
        var then = THEN_DAY.matcher(said);
        if (then.matches()) return Optional.of(FeatureResult.of(WeatherAlertCodes.WEATHER_QUERY)
                .with(ResultFields.DATE, said.contains(WeatherAlertWords.KIA) ? message.today().plusDays(2)
                : said.contains(WeatherAlertWords.TOI) ? message.today() : message.today().plusDays(1))
                .run(WeatherAlertMessages.FORECAST_COMMAND.formatted(message.original(then, 1))));
        boolean untilDry = WHEN_STOPS.matcher(said).matches();
        if (field == null && !sameDay && !untilDry) return Optional.empty();
        var trip = context.at(WeatherAlertConstants.TRIP_STEP)
                ? alerts.times(message.userId()).stream().filter(t -> t.getLabel() == RainAlertTime.Label.TRIP).findFirst()
                : Optional.<RainAlertTime>empty();
        UserPlace place = trip.map(t -> alerts.placeFor(message.userId(), t)).orElseGet(() -> forecasts.placeOf(message.userId()));
        LocalDate day = trip.map(RainAlertTime::getOnDay).orElse(message.today());
        LocalDateTime from = day.equals(message.today()) ? message.now().withMinute(0).withSecond(0).withNano(0)
                : day.atTime(WeatherAlertConstants.DAY_FROM, 0);
        var sky = SkyWindow.of(forecasts.hours(place, message.context().user().zone()), from, day.atTime(WeatherAlertConstants.DAY_TO, 0));
        var result = FeatureResult.of(WeatherAlertCodes.WEATHER_QUERY).with(ResultFields.FIELD, field).with(ResultFields.DATE, sameDay ? "same" : null);
        if (sky.empty()) return Optional.of(result.say(WeatherAlertMessages.NO_FORECAST));
        if (untilDry) return Optional.of(whenDry(sky, place, day));
        return Optional.of(result.say(sameDay ? advice(sky, place, day, message.today()) : text(field, sky, place, day, message.today())));
    }

    /** Bot không thấy trời thật, chỉ hẹn giờ theo lúc dự báo hết mưa. */
    private static FeatureResult whenDry(SkyWindow sky, UserPlace place, LocalDate day) {
        var result = FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_ADD).with(ResultFields.WHEN, "stop");
        return sky.firstRain().map(s -> result.run(WeatherAlertMessages.STOP_COMMAND.formatted(s.until().getHour(), s.until().toLocalDate()
                .format(DateTimeFormatter.ofPattern("d/M")))))
                .orElseGet(() -> result.say(WeatherAlertMessages.NO_RAIN.formatted(place.name(), sky.rainChance())));
    }

    private static String text(String field, SkyWindow sky, UserPlace place, LocalDate day, LocalDate today) {
        return switch (field) {
            case "rain_end" -> sky.firstRain().map(s -> WeatherAlertMessages.RAIN_ENDS.formatted(place.name(), s.from().getHour(), s.until().getHour()))
                    .orElse(WeatherAlertMessages.NO_RAIN.formatted(place.name(), sky.rainChance()));
            case WeatherAlertWords.INTENSITY -> WeatherAlertMessages.INTENSITY.formatted(place.name(), String.valueOf(sky.rainAmount())
                    .replace('.', ','), sky.heavy() ? WeatherAlertMessages.IS_HEAVY : WeatherAlertMessages.IS_LIGHT);
            case "dry_window" -> dry(sky, place);
            case WeatherAlertWords.TEMPERATURE -> WeatherAlertMessages.TEMPERATURE.formatted(place.name(), WeatherRuleView.day(day, today)
                    .toLowerCase(Locale.ROOT), Math.round(sky.coldest()), Math.round(sky.hottest()));
            default -> advice(sky, place, day, today);
        };
    }

    private static String dry(SkyWindow sky, UserPlace place) {
        Integer from = null;
        int until = 0;
        for (HourForecast h : sky.hours()) {
            if (!SkyWindow.wet(h)) {
                if (from == null) from = h.at().getHour();
                until = h.at().getHour() + 1;
            } else if (from != null) break;
        }
        return from == null ? WeatherAlertMessages.NO_DRY_WINDOW.formatted(place.name()) : WeatherAlertMessages.DRY_WINDOW.formatted(place.name(), from, until);
    }

    private static String advice(SkyWindow sky, UserPlace place, LocalDate day, LocalDate today) {
        String bring = sky.rainChance() >= WeatherAlertConstants.RAIN_PERCENT ? WeatherAlertMessages.BRING_RAIN
                : sky.coldest() <= WeatherKind.COLD.threshold() ? WeatherAlertMessages.BRING_WARM
                : sky.hottest() >= WeatherKind.HEAT.threshold() ? WeatherAlertMessages.BRING_SUN : WeatherAlertMessages.BRING_LIGHT;
        return WeatherAlertMessages.ADVICE.formatted(place.name(), WeatherRuleView.day(day, today).toLowerCase(Locale.ROOT),
                Math.round(sky.coldest()), Math.round(sky.hottest()), sky.rainChance(), bring);
    }
}
