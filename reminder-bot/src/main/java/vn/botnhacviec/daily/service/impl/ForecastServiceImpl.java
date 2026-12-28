package vn.botnhacviec.daily.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.daily.constants.DailyCodes;
import vn.botnhacviec.daily.constants.DailyInfoMessages;
import vn.botnhacviec.daily.constants.DailyInfoPatterns;
import vn.botnhacviec.daily.constants.ForecastConstants;
import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.repository.DailyInfoRepository;
import vn.botnhacviec.daily.service.ForecastService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.net.http.HttpClient;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ForecastServiceImpl implements ForecastService {

    private static final Logger log = LoggerFactory.getLogger(ForecastServiceImpl.class);
    private static final UserPlace DEFAULT = new UserPlace(DailyInfoMessages.HA_NOI, ForecastConstants.HANOI_LATITUDE, ForecastConstants.HANOI_LONGITUDE);

    private record Cached(List<HourForecast> hours, Instant until) {
    }

    private final RestClient http;
    private final DailyInfoRepository repository;
    private final TimeProvider time;
    private final boolean enabled;
    private final String weatherUrl;
    private final String geocodeUrl;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public ForecastServiceImpl(RestClient.Builder builder, DailyInfoRepository repository, TimeProvider time,
            @Value("${app.daily.enabled:true}") boolean enabled,
                               @Value("${app.daily.weather-url:https://api.open-meteo.com/v1/forecast}") String weatherUrl,
                               @Value("${app.daily.geocode-url:https://geocoding-api.open-meteo.com/v1/search}") String geocodeUrl) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(ForecastConstants.CONNECT_TIMEOUT).build());
        factory.setReadTimeout(ForecastConstants.READ_TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
        this.repository = repository;
        this.time = time;
        this.enabled = enabled;
        this.weatherUrl = weatherUrl;
        this.geocodeUrl = geocodeUrl;
    }

    @Override
    public UserPlace placeOf(long userId) {
        return repository.findAppUserByIdAndPlaceName(userId).stream().findFirst().orElse(DEFAULT);
    }

    @Override
    public Optional<UserPlace> find(String name) {
        if (!enabled) return Optional.empty();
        String search = DailyInfoPatterns.TP_HCM_HO_CHI.matcher(ChatLanguage.fold(name)).matches() ? DailyInfoMessages.HO_CHI_MINH : name.strip();
        try {
            Map<String, Object> body = http.get().uri(geocodeUrl + "?name={n}&count=5&language=vi", search).retrieve().body(new ParameterizedTypeReference<>() {
            });
            var results = body == null ? null : (List<?>) body.get("results");
            if (results == null) return Optional.empty();
            return results.stream().map(r -> (Map<?, ?>) r).filter(r -> DailyCodes.VN.equals(r.get("country_code"))).findFirst()
                    .map(r -> new UserPlace(String.valueOf(r.get("name")), number(r.get("latitude")), number(r.get("longitude"))));
        } catch (RuntimeException e) {
            log.warn("Không tìm được nơi xem dự báo: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    @Override
    public void usePlace(long userId, UserPlace place) {
        repository.updateAppUserPlaceNamePlaceLatById(place.name(), place.lat(), place.lon(), userId);
    }

    @Override
    public List<HourForecast> hours(UserPlace place, ZoneId zone) {
        if (!enabled) return List.of();
        String key = place.lat() + "," + place.lon() + "," + zone;
        var hit = cache.get(key);
        if (hit != null && time.now().isBefore(hit.until())) return hit.hours();
        try {
            Map<String, Object> body = http.get().uri(weatherUrl
                    + "?latitude={a}&longitude={o}&hourly=temperature_2m,precipitation_probability,precipitation,wind_speed_10m&timezone={z}&forecast_days=7",
                    place.lat(), place.lon(), zone.getId()).retrieve().body(new ParameterizedTypeReference<>() {
            });
            if (body == null || !(body.get("hourly") instanceof Map<?, ?> hourly)) return List.of();
            var hours = read(hourly);
            if (cache.size() > ForecastConstants.MAX_CACHED) cache.clear();
            cache.put(key, new Cached(hours, time.now().plus(ForecastConstants.CACHE)));
            return hours;
        } catch (RuntimeException e) {
            log.warn("Không lấy được dự báo theo giờ: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    private static List<HourForecast> read(Map<?, ?> hourly) {
        var times = (List<?>) hourly.get("time");
        var out = new ArrayList<HourForecast>();
        for (int i = 0; i < times.size(); i++) out.add(new HourForecast(LocalDateTime.parse(String.valueOf(times.get(i))), at(hourly, "temperature_2m", i),
                (int) at(hourly, "precipitation_probability", i), at(hourly, "precipitation", i), at(hourly, "wind_speed_10m", i)));
        return List.copyOf(out);
    }

    private static double at(Map<?, ?> hourly, String field, int i) {
        return number(((List<?>) hourly.get(field)).get(i));
    }

    /** Giờ thiếu số liệu thì coi là 0. */
    private static double number(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0;
    }
}
