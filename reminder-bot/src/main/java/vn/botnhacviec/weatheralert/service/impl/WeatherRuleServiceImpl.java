package vn.botnhacviec.weatheralert.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.daily.service.ForecastService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;
import vn.botnhacviec.weatheralert.domain.WeatherRule;
import vn.botnhacviec.weatheralert.dto.SkyWindow;
import vn.botnhacviec.weatheralert.repository.WeatherRuleRepository;
import vn.botnhacviec.weatheralert.service.WeatherRuleService;
import vn.botnhacviec.weatheralert.utils.WeatherRuleView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
public class WeatherRuleServiceImpl implements WeatherRuleService {

    private final WeatherRuleRepository rules;
    private final ForecastService forecasts;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public WeatherRuleServiceImpl(WeatherRuleRepository rules, ForecastService forecasts, UserNotificationService notifications,
                                  AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.rules = rules;
        this.forecasts = forecasts;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    @Transactional
    public Optional<WeatherRule> add(WeatherRule rule) {
        return all(rule.getUserId()).size() >= WeatherAlertConstants.MAX_RULES ? Optional.empty() : Optional.of(rules.save(rule));
    }

    @Override
    public List<WeatherRule> all(long userId) {
        return rules.findByUserIdOrderById(userId);
    }

    @Override
    public Optional<WeatherRule> find(long userId, long id) {
        return rules.findById(id).filter(r -> r.getUserId() == userId);
    }

    @Override
    @Transactional
    public WeatherRule change(WeatherRule rule, Consumer<WeatherRule> change) {
        change.accept(rule);
        return rules.save(rule);
    }

    @Override
    @Transactional
    public void remove(WeatherRule rule) {
        rules.delete(rule);
    }

    @Override
    public int sendDue() {
        int sent = 0;
        for (var rule : rules.findAll()) {
            var user = users.findById(rule.getUserId());
            if (user.isPresent() && check(rule, user.get())) sent++;
        }
        return sent;
    }

    private boolean check(WeatherRule rule, AppUser user) {
        LocalDateTime now = time.nowIn(user.zone());
        LocalDate today = now.toLocalDate();
        LocalDate target = rule.isEveningBefore() ? today.plusDays(1) : today;
        if (rule.getUntilOn() != null && target.isAfter(rule.getUntilOn()) || rule.getOnDay() != null && target.isAfter(rule.getOnDay())) {
            remove(rule);
            return false;
        }
        LocalDateTime due = today.atTime(rule.getCheckAt());
        boolean wanted = rule.getOnDay() == null ? !rule.isWeekdaysOnly()
                || target.getDayOfWeek().getValue() <= DayOfWeek.FRIDAY.getValue() : rule.getOnDay().equals(target);
        boolean already = rule.getLastCheckedOn() != null && !rule.getLastCheckedOn().isBefore(today);
        if (!wanted || already || now.isBefore(due) || now.isAfter(due.plusMinutes(WeatherAlertConstants.RETRY_MINUTES))) return false;
        var place = forecasts.placeOf(user.getId());
        var hours = forecasts.hours(place, user.zone());
        if (hours.isEmpty()) return false;
        Integer claimed = transactions.execute(tx -> rules.claim(rule.getId(), today));
        if (claimed == null || claimed == 0) return false;
        return tell(rule, window(rule, hours, target, now), target, today, place.name());
    }

    private static SkyWindow window(WeatherRule rule, List<HourForecast> hours, LocalDate day, LocalDateTime now) {
        int from = WeatherAlertConstants.AFTERNOON.equals(rule.getPart()) ? WeatherAlertConstants.AFTERNOON_FROM
                : WeatherAlertConstants.EVENING.equals(rule.getPart()) ? WeatherAlertConstants.EVENING_FROM
                : WeatherAlertConstants.DAY_FROM;
        int until = WeatherAlertConstants.MORNING.equals(rule.getPart()) ? WeatherAlertConstants.MORNING_TO
                : WeatherAlertConstants.AFTERNOON.equals(rule.getPart()) ? WeatherAlertConstants.EVENING_FROM
                : WeatherAlertConstants.DAY_TO;
        LocalDateTime start = day.atTime(from, 0);
        // Giờ đã qua trong ngày thì không tính
        return SkyWindow.of(hours, now.isAfter(start) ? now.withMinute(0).withSecond(0).withNano(0) : start, day.atTime(until, 0));
    }

    private boolean tell(WeatherRule rule, SkyWindow sky, LocalDate target, LocalDate today, String place) {
        boolean met = switch (rule.getKind()) {
            case RAIN -> sky.rainChance() >= rule.getThreshold();
            case DRY -> sky.rainChance() < rule.getThreshold();
            case HEAT -> Math.round(sky.hottest()) >= rule.getThreshold();
            case COLD -> Math.round(sky.coldest()) <= rule.getThreshold();
            case WIND -> sky.wind() >= rule.getThreshold();
        };
        String text = met ? WeatherRuleView.fired(rule, sky, target, today, place) : rule.isNextDayIfNot() ? WeatherRuleView.moved(rule, sky, target, today)
                : rule.isTellIfNot() ? WeatherRuleView.calm(rule, sky, target, today, place) : null;
        if (rule.getOnDay() != null) {
            if (!met && rule.isNextDayIfNot()) change(rule, r -> r.setOnDay(target.plusDays(1)));
            else remove(rule);
        }
        return text != null && notifications.send(rule.getUserId(), OutgoingMessage.of(text), FeatureKind.WEATHER_RULE, "", rule.getId().toString());
    }
}
