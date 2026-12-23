package vn.botnhacviec.support;

import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.service.ForecastService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** Dự báo dựng sẵn để test không gọi ra mạng. Mặc định trời mát, ít mưa. */
public class FakeForecast implements ForecastService {

    private static final UserPlace HANOI = new UserPlace("Hà Nội", 21, 105);

    private final MutableClock clock;
    private final Map<Long, UserPlace> places = new ConcurrentHashMap<>();
    /** Thời tiết của một giờ bất kỳ, test tự thay. */
    public volatile Function<LocalDateTime, HourForecast> sky = FakeForecast::mild;

    public FakeForecast(MutableClock clock) {
        this.clock = clock;
    }

    public static HourForecast mild(LocalDateTime at) {
        return new HourForecast(at, 24, 10, 0, 8);
    }

    public static HourForecast rain(LocalDateTime at, int chance, double amount) {
        return new HourForecast(at, 24, chance, amount, 12);
    }

    @Override
    public UserPlace placeOf(long userId) {
        return places.getOrDefault(userId, HANOI);
    }

    @Override
    public Optional<UserPlace> find(String name) {
        return Optional.of(new UserPlace(name, 16, 108));
    }

    @Override
    public void usePlace(long userId, UserPlace place) {
        places.put(userId, place);
    }

    @Override
    public List<HourForecast> hours(UserPlace place, ZoneId zone) {
        var start = LocalDateTime.ofInstant(clock.instant(), zone).toLocalDate().atStartOfDay();
        var out = new ArrayList<HourForecast>();
        for (int i = 0; i < 7 * 24; i++) out.add(sky.apply(start.plusHours(i)));
        return out;
    }
}
