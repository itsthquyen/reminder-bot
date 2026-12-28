package vn.botnhacviec.weatheralert.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.constants.WhenPatterns;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.weatheralert.constants.WeatherAlertCodes;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;
import vn.botnhacviec.weatheralert.constants.WeatherAlertMessages;
import vn.botnhacviec.weatheralert.constants.WeatherAlertWords;
import vn.botnhacviec.weatheralert.domain.RainAlertSetting;
import vn.botnhacviec.weatheralert.domain.RainAlertTime.Label;
import vn.botnhacviec.weatheralert.domain.RainAlertTime;
import vn.botnhacviec.weatheralert.service.RainAlertService;
import vn.botnhacviec.weatheralert.service.RainQuestionReader;
import vn.botnhacviec.weatheralert.utils.WeatherRuleView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.weatheralert.constants.WeatherAlertPatterns.*;

/** “Mình đi làm 7h30 về 17h30, sắp mưa thì báo”, “cuối tuần mình đi Đà Lạt, có mưa thì báo”. */
@Service
public class RainAlertHandlerImpl implements FeatureHandler {

    private final RainAlertService alerts;
    private final RainQuestionReader questions;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public RainAlertHandlerImpl(RainAlertService alerts, RainQuestionReader questions, FeatureContextService contexts, WhenReader when) {
        this.alerts = alerts;
        this.questions = questions;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.RAIN_ALERT;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (TURN_ON.matcher(said).matches() && !alerts.times(message.userId()).isEmpty()) return Optional.of(set(message, s -> s.setEnabled(true)));
        var commute = commute(message);
        return commute.isPresent() ? commute : trip(message);
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var again = handle(message);
        if (again.isPresent()) return again;
        var answer = questions.answer(message, context);
        if (answer.isPresent()) return answer;
        if (context.at(WeatherAlertConstants.WARNED_STEP)) {
            var reaction = warned(message);
            if (reaction.isPresent()) return reaction;
        }
        return context.at(WeatherAlertConstants.TRIP_STEP) ? tripChange(message) : settings(message).or(() -> times(message));
    }

    private void open(FeatureMessage message, String step) {
        contexts.open(message.accountId(), kind(), step, "");
    }

    // ------------------------------------------------------------------ khai báo

    private Optional<FeatureResult> commute(FeatureMessage message) {
        if (!COMMUTE.matcher(message.folded()).matches()) return Optional.empty();
        var clocks = new ArrayList<LocalTime>();
        Matcher clock = WhenPatterns.CLOCK.matcher(message.folded());
        while (clock.find()) when.time(message.text().substring(clock.start(), clock.end()), message.now()).ifPresent(clocks::add);
        if (clocks.size() < 2) return Optional.empty();
        long user = message.userId();
        alerts.clear(user, Label.LEAVE);
        alerts.clear(user, Label.RETURN);
        alerts.save(new RainAlertTime(user, Label.LEAVE, WeatherAlertConstants.ALL_DAYS, null, clocks.get(0), null));
        alerts.save(new RainAlertTime(user, Label.RETURN, WeatherAlertConstants.ALL_DAYS, null, clocks.get(1), null));
        var setting = alerts.change(user, s -> s.setEnabled(true));
        open(message, "");
        return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_ON).with(ResultFields.LEAVE, clocks.get(0)).with(ResultFields.RETURN, clocks.get(1))
                .say(WeatherAlertMessages.ALERT_ON.formatted(VnFormat.duration(setting.getBeforeMinutes()), lines(user))));
    }

    private Optional<FeatureResult> trip(FeatureMessage message) {
        Matcher trip = TRIP.matcher(message.folded());
        if (!trip.matches()) return Optional.empty();
        String span = message.original(trip, 1);
        LocalDate day = WEEKEND.matcher(trip.group(1)).matches() ? message.today().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
                : when.date(span, message.now()).orElse(null);
        if (day == null) return Optional.empty();
        var at = when.time(span, message.now());
        String to = HOME_TOWN.matcher(trip.group(2)).matches() ? null : message.original(trip, 2);
        long user = message.userId();
        alerts.clear(user, Label.TRIP);
        var saved = alerts.save(new RainAlertTime(user, Label.TRIP, WeatherAlertConstants.ALL_DAYS, day, at.orElse(WeatherAlertConstants.TRIP_CHECK), to));
        alerts.change(user, s -> s.setEnabled(true));
        open(message, WeatherAlertConstants.TRIP_STEP);
        return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_TRIP).with(ResultFields.DATE, day).with(ResultFields.PLACE, to)
                .say(WeatherAlertMessages.TRIP_ADDED.formatted(WeatherRuleView.day(day, message.today()),
                alerts.placeFor(user, saved).name(), at.map(t -> WeatherAlertMessages.TRIP_WHEN.formatted(VnFormat.time(t))).orElse(""))));
    }

    private String lines(long userId) {
        return alerts.times(userId).stream().map(t -> WeatherAlertMessages.TIME_LINE.formatted(switch (t.getLabel()) {
            case LEAVE -> WeatherAlertMessages.LEAVE;
            case RETURN -> WeatherAlertMessages.RETURN;
            case EXTRA -> WeatherAlertMessages.EXTRA;
            case TRIP -> WeatherAlertMessages.TRIP;
        }, VnFormat.time(t.getAt()), WeatherAlertMessages.TIME_DAYS.formatted(t.getOnDay() != null ? WeatherRuleView.DAY.format(t.getOnDay())
                : t.getDays().equals(WeatherAlertConstants.WEEKDAYS) ? WeatherAlertMessages.WEEKDAYS
                        : t.getDays().equals(WeatherAlertConstants.ALL_DAYS) ? WeatherAlertMessages.EVERY_DAY
                : t.getDays().chars().mapToObj(c -> VnFormat.dayName(DayOfWeek.of(c - '0'))).collect(Collectors.joining(", "))),
                t.getPlace() == null ? "" : WeatherAlertMessages.TIME_PLACE.formatted(t.getPlace()))).collect(Collectors.joining());
    }

    private FeatureResult set(FeatureMessage message, Consumer<RainAlertSetting> change) {
        var s = alerts.change(message.userId(), change);
        open(message, "");
        String extra = (s.isHeavyOnly() ? WeatherAlertMessages.ALERT_HEAVY : "")
                + (s.getVehicle() == null ? "" : WeatherAlertMessages.ALERT_VEHICLE.formatted(s.getVehicle()));
        return FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SET)
                .say(WeatherAlertMessages.ALERT_CHANGED.formatted(VnFormat.duration(s.getBeforeMinutes()), extra, lines(message.userId())));
    }

    // ------------------------------------------------------------------ chỉnh

    private Optional<FeatureResult> settings(FeatureMessage message) {
        String said = message.folded();
        Matcher before = BEFORE.matcher(said);
        if (before.matches()) {
            int minutes = Math.clamp(Integer.parseInt(before.group(1)), 5, 180);
            return Optional.of(set(message, s -> s.setBeforeMinutes(minutes)).with(ResultFields.BEFORE, minutes));
        }
        if (EARLIER.matcher(said).matches()) return Optional.of(set(message,
                s -> s.setBeforeMinutes(s.getBeforeMinutes() + WeatherAlertConstants.EARLIER_BY_MINUTES))
                .with(ResultFields.BEFORE, "more"));
        if (LIGHT_IS_FINE.matcher(said).matches()) return Optional.of(set(message, s -> s.setHeavyOnly(true)).with(ResultFields.MIN, "moderate"));
        Matcher places = PLACES.matcher(said);
        if (places.matches()) {
            String home = message.original(places, 1);
            String work = message.original(places, 2);
            return Optional.of(set(message, s -> {
                s.setHome(home);
                s.setWork(work);
            }).with(ResultFields.HOME, home).with(ResultFields.WORK, work));
        }
        Matcher vehicle = VEHICLE.matcher(said);
        if (vehicle.matches()) {
            String by = message.original(vehicle, vehicle.group(1) != null ? 1 : 2);
            return Optional.of(set(message, s -> s.setVehicle(by))
                    .with(ResultFields.VEHICLE, vehicle.group(1) != null && vehicle.group(1).equals(WeatherAlertWords.BO) ? message.text()
                    : by));
        }
        if (OFF.matcher(said).matches()) {
            alerts.change(message.userId(), s -> s.setEnabled(false));
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_OFF).say(WeatherAlertMessages.ALERT_OFF));
        }
        if (STATUS.matcher(said).matches()) return Optional.of(set(message, s -> { }).as(WeatherAlertCodes.RAIN_ALERT_STATUS));
        if (ALSO_HEAT.matcher(said).matches()) return Optional.of(FeatureResult.ask(WeatherAlertMessages.ASK_HEAT));
        if (OTHER_CHANNEL.matcher(said).matches()) return Optional.of(FeatureResult.ask(WeatherAlertMessages.ASK_CHANNEL));
        return Optional.empty();
    }

    private Optional<FeatureResult> times(FeatureMessage message) {
        String said = message.folded();
        long user = message.userId();
        if (WEEKDAYS.matcher(said).matches() || MONDAY_TO_FRIDAY.matcher(said).matches()) {
            alerts.times(user).stream().filter(t -> t.getOnDay() == null).forEach(t -> {
                t.setDays(WeatherAlertConstants.WEEKDAYS);
                alerts.save(t);
            });
            return Optional.of(set(message, s -> { }).with(ResultFields.DAYS, "weekdays"));
        }
        Matcher off = DAY_OFF.matcher(said);
        if (off.matches()) return when.date(message.original(off, off.group(1) != null ? 1 : 2), message.now()).map(day -> skip(message, day));
        Matcher extra = EXTRA_TIME.matcher(said);
        if (extra.matches()) return when.time(message.original(extra, 2), message.now()).map(at -> {
            var t = new RainAlertTime(user, Label.EXTRA, WeatherAlertConstants.ALL_DAYS, null, at, null);
            t.setNote(message.original(extra, 1));
            alerts.save(t);
            open(message, "");
            return FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_ADD).with(ResultFields.TIME, at)
                    .say(WeatherAlertMessages.ALERT_ADDED.formatted(VnFormat.time(at), lines(user)));
        });
        Matcher leave = NEW_LEAVE.matcher(said);
        if (leave.matches()) return when.time(message.original(leave, 1), message.now()).map(at -> {
            alerts.times(user).stream().filter(t -> t.getLabel() == Label.LEAVE && t.getOnDay() == null).forEach(t -> {
                t.setAt(at);
                alerts.save(t);
            });
            return set(message, s -> { }).with(ResultFields.LEAVE, at);
        });
        return otherReturn(message);
    }

    /** “thứ 7 về lúc 12h” đổi hẳn giờ về thứ Bảy; “mai mình về trễ, 20h” chỉ riêng ngày mai. */
    private Optional<FeatureResult> otherReturn(FeatureMessage message) {
        Matcher back = ONE_DAY_RETURN.matcher(message.folded());
        if (!back.matches()) return Optional.empty();
        var day = when.date(message.original(back, 1), message.now());
        var at = when.time(message.original(back, 2), message.now());
        if (day.isEmpty() || at.isEmpty()) return Optional.empty();
        long user = message.userId();
        boolean weekly = DAY_OF_WEEK.matcher(back.group(1)).matches() && !LATE_OR_EARLY.matcher(message.folded()).matches();
        String digit = Integer.toString(day.get().getDayOfWeek().getValue());
        if (weekly) alerts.times(user).stream().filter(t -> t.getLabel() == Label.RETURN && t.getOnDay() == null).forEach(t -> {
            t.setDays(t.getDays().replace(digit, ""));
            alerts.save(t);
        });
        alerts.save(new RainAlertTime(user, Label.RETURN, weekly ? digit : WeatherAlertConstants.ALL_DAYS, weekly ? null : day.get(), at.get(), null));
        open(message, "");
        String code = List.of(WeatherAlertCodes.MO, WeatherAlertCodes.TU, WeatherAlertCodes.WE, WeatherAlertCodes.TH, WeatherAlertCodes.FR,
                WeatherAlertCodes.SA, WeatherAlertCodes.SU).get(day.get().getDayOfWeek().getValue() - 1);
        return Optional.of(weekly ? set(message, s -> { }).with(ResultFields.DAY, code).with(ResultFields.RETURN, at.get())
                : FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_ONCE).with(ResultFields.DATE, day.get()).with(ResultFields.RETURN, at.get())
                        .say(WeatherAlertMessages.ALERT_ONCE.formatted(WeatherRuleView.DAY.format(day.get()), VnFormat.time(at.get()))));
    }

    private FeatureResult skip(FeatureMessage message, LocalDate day) {
        alerts.change(message.userId(), s -> s.setSkipOn(day));
        open(message, "");
        return FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SKIP).with(ResultFields.DATE, day)
                .say(WeatherAlertMessages.ALERT_SKIP.formatted(WeatherRuleView.DAY.format(day)));
    }

    // ------------------------------------------------------------------ vừa báo mưa

    private Optional<FeatureResult> warned(FeatureMessage message) {
        String said = message.folded();
        if (THANKS.matcher(said).matches()) return Optional.of(FeatureResult.of(WeatherAlertCodes.ACK).say(WeatherAlertMessages.WELCOME));
        if (NOT_RAINING.matcher(said).matches()) return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_FEEDBACK)
                .with(ResultFields.WRONG, true).say(WeatherAlertMessages.FEEDBACK_WRONG));
        if (TOO_LATE.matcher(said).matches()) {
            var s = alerts.change(message.userId(), x -> x.setBeforeMinutes(x.getBeforeMinutes() + WeatherAlertConstants.EARLIER_BY_MINUTES));
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_FEEDBACK).with(ResultFields.LATE, true)
                    .say(WeatherAlertMessages.FEEDBACK_LATE.formatted(VnFormat.duration(s.getBeforeMinutes()))));
        }
        return FORWARD.matcher(said).matches() ? Optional.of(FeatureResult.ask(WeatherAlertMessages.CANNOT_SEND)) : Optional.empty();
    }

    // ------------------------------------------------------------------ chuyến đi

    private Optional<FeatureResult> tripChange(FeatureMessage message) {
        String said = message.folded();
        var trip = alerts.times(message.userId()).stream().filter(t -> t.getLabel() == Label.TRIP).findFirst();
        if (trip.isEmpty()) return Optional.empty();
        open(message, WeatherAlertConstants.TRIP_STEP);
        if (TRIP_CANCEL.matcher(said).matches()) {
            alerts.clear(message.userId(), Label.TRIP);
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_REMOVE).say(WeatherAlertMessages.TRIP_REMOVED));
        }
        Matcher delay = TRIP_DELAY.matcher(said);
        if (delay.matches()) return when.date(message.original(delay, 1), message.now()).map(day -> {
            trip.get().setOnDay(day);
            alerts.save(trip.get());
            return FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SET).with(ResultFields.DATE, day)
                    .say(WeatherAlertMessages.TRIP_MOVED.formatted(WeatherRuleView.DAY.format(day)));
        });
        if (NEXT_DAY_RETURN.matcher(said).matches()) {
            LocalDate back = trip.get().getOnDay().plusDays(1);
            alerts.save(new RainAlertTime(message.userId(), Label.EXTRA, WeatherAlertConstants.ALL_DAYS, back,
                    WeatherAlertConstants.TRIP_CHECK, trip.get().getPlace()));
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SET).with(ResultFields.RETURN_DATE, "next_day")
                    .say(WeatherAlertMessages.TRIP_RETURN.formatted(WeatherRuleView.DAY.format(back))));
        }
        if (FROM_EVENING.matcher(said).matches()) {
            // Báo trước đủ lâu để rơi vào tối hôm trước chuyến đi
            alerts.save(new RainAlertTime(message.userId(), Label.EXTRA, WeatherAlertConstants.ALL_DAYS, trip.get().getOnDay()
                    .minusDays(1), WeatherAlertConstants.EVENING_CHECK, trip.get().getPlace()));
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SET).with(ResultFields.BEFORE, "evening").say(WeatherAlertMessages.TRIP_EVENING));
        }
        if (ROUTE.matcher(said).matches()) return Optional.of(FeatureResult.ask(WeatherAlertMessages.ROUTE));
        Matcher with = WITH.matcher(said);
        if (with.matches()) {
            trip.get().setNote(message.text());
            alerts.save(trip.get());
            return Optional.of(FeatureResult.of(WeatherAlertCodes.RAIN_ALERT_SET).with(ResultFields.NOTE, message.original(with, 1))
                    .say(WeatherAlertMessages.TRIP_NOTE.formatted(message.text())));
        }
        var other = settings(message);
        open(message, WeatherAlertConstants.TRIP_STEP);
        return other;
    }
}
