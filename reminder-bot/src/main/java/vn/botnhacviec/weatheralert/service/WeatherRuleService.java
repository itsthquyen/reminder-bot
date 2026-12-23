package vn.botnhacviec.weatheralert.service;

import vn.botnhacviec.weatheralert.domain.WeatherRule;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Lời nhắc phụ thuộc vào thời tiết. */
public interface WeatherRuleService {

    /** Rỗng khi đã đủ số lời nhắc. */
    Optional<WeatherRule> add(WeatherRule rule);

    List<WeatherRule> all(long userId);

    Optional<WeatherRule> find(long userId, long id);

    WeatherRule change(WeatherRule rule, Consumer<WeatherRule> change);

    void remove(WeatherRule rule);

    /** Xem dự báo cho các lời nhắc tới giờ. Trả về số tin đã gửi. */
    int sendDue();
}
