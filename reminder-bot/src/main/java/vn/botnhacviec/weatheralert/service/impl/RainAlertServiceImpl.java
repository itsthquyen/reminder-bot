package vn.botnhacviec.weatheralert.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.service.ForecastService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.weatheralert.constants.WeatherAlertConstants;
import vn.botnhacviec.weatheralert.constants.WeatherAlertMessages;
import vn.botnhacviec.weatheralert.constants.WeatherAlertWords;
import vn.botnhacviec.weatheralert.domain.RainAlertSetting;
import vn.botnhacviec.weatheralert.domain.RainAlertTime;
import vn.botnhacviec.weatheralert.dto.SkyWindow;
import vn.botnhacviec.weatheralert.repository.RainAlertSettingRepository;
import vn.botnhacviec.weatheralert.repository.RainAlertTimeRepository;
import vn.botnhacviec.weatheralert.service.RainAlertService;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
public class RainAlertServiceImpl implements RainAlertService {

    private final RainAlertSettingRepository settings;
    private final RainAlertTimeRepository times;
    private final ForecastService forecasts;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public RainAlertServiceImpl(RainAlertSettingRepository settings, RainAlertTimeRepository times, ForecastService forecasts,
            UserNotificationService notifications,
                                AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.settings = settings;
        this.times = times;
        this.forecasts = forecasts;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    public Optional<RainAlertSetting> setting(long userId) {
        return settings.findById(userId);
    }

    @Override
    @Transactional
    public RainAlertSetting change(long userId, Consumer<RainAlertSetting> change) {
        var setting = settings.findById(userId).orElseGet(() -> new RainAlertSetting(userId));
        change.accept(setting);
        return settings.save(setting);
    }

    @Override
    public List<RainAlertTime> times(long userId) {
        return times.findByUserIdOrderByAt(userId);
    }

    @Override
    @Transactional
    public RainAlertTime save(RainAlertTime at) {
        return times.save(at);
    }

    @Override
    @Transactional
    public void clear(long userId, RainAlertTime.Label label) {
        times.deleteByUserIdAndLabel(userId, label);
    }

    @Override
    public UserPlace placeFor(long userId, RainAlertTime at) {
        var setting = settings.findById(userId);
        String name = at.getPlace() != null ? at.getPlace() : at.getLabel() == RainAlertTime.Label.RETURN
                ? setting.map(RainAlertSetting::getWork).orElse(null) : setting.map(RainAlertSetting::getHome).orElse(null);
        return name == null ? forecasts.placeOf(userId) : forecasts.find(name).orElseGet(() -> forecasts.placeOf(userId));
    }

    @Override
    public int sendDue() {
        int sent = 0;
        for (var setting : settings.findByEnabledTrue()) {
            var user = users.findById(setting.getUserId());
            if (user.isEmpty()) continue;
            var today = time.nowIn(user.get().zone()).toLocalDate();
            var all = times(user.get().getId());
            for (var at : all) if (!today.equals(setting.getSkipOn()) && !replaced(at, all, today) && check(setting, at, user.get())) sent++;
        }
        return sent;
    }

    /** Hôm nay có giờ riêng cùng loại thì giờ thường ngày nhường chỗ. */
    private static boolean replaced(RainAlertTime at, List<RainAlertTime> all, LocalDate today) {
        return at.getOnDay() == null && all.stream().anyMatch(o -> o.getLabel() == at.getLabel() && today.equals(o.getOnDay()));
    }

    private boolean check(RainAlertSetting setting, RainAlertTime at, AppUser user) {
        LocalDateTime now = time.nowIn(user.zone());
        LocalDate today = now.toLocalDate();
        if (!at.fallsOn(today)) return false;
        LocalDateTime leaving = today.atTime(at.getAt());
        if (now.isBefore(leaving.minusMinutes(setting.getBeforeMinutes())) || !now.isBefore(leaving) || today.equals(at.getLastSentOn())) return false;
        var place = placeFor(user.getId(), at);
        var hours = forecasts.hours(place, user.zone());
        if (hours.isEmpty()) return false;
        var sky = SkyWindow.of(hours, leaving.withMinute(0), leaving.withMinute(0).plusHours(WeatherAlertConstants.TRAVEL_HOURS));
        Integer claimed = transactions.execute(tx -> times.claim(at.getId(), today));
        if (claimed == null || claimed == 0 || sky.rainChance() < WeatherAlertConstants.RAIN_PERCENT || setting.isHeavyOnly() && !sky.heavy()) return false;
        change(user.getId(), s -> s.setWarnedDay(today));
        long minutes = Duration.between(now, leaving).toMinutes();
        return notifications.send(user.getId(), OutgoingMessage.of(WeatherAlertMessages.WARN.formatted(VnFormat.duration(Math.max(1,
                minutes)), going(at.getLabel()), place.name(),
                sky.rainChance(), sky.heavy() ? WeatherAlertMessages.WARN_HEAVY : "", advice(setting.getVehicle()))),
                        FeatureKind.RAIN_ALERT, WeatherAlertConstants.WARNED_STEP, "");
    }

    private static String going(RainAlertTime.Label label) {
        return switch (label) {
            case LEAVE -> WeatherAlertMessages.WARN_LEAVE;
            case RETURN -> WeatherAlertMessages.WARN_RETURN;
            case EXTRA -> WeatherAlertMessages.WARN_EXTRA;
            case TRIP -> WeatherAlertMessages.WARN_TRIP;
        };
    }

    private static String advice(String vehicle) {
        String v = vehicle == null ? "" : ChatLanguage.fold(vehicle);
        return v.contains(WeatherAlertWords.BO) || v.contains(WeatherAlertWords.BUYT) ? WeatherAlertMessages.WARN_WALK
                : v.contains(WeatherAlertWords.O_TO) || v.contains(WeatherAlertWords.HOI) || v.contains(WeatherAlertWords.TAXI) ? ""
                : WeatherAlertMessages.WARN_BIKE;
    }
}
