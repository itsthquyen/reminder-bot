package vn.botnhacviec.daily.service;

import vn.botnhacviec.daily.dto.HourForecast;
import vn.botnhacviec.daily.dto.UserPlace;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/** Dự báo theo giờ của Open-Meteo. Chỉ gửi ra ngoài tọa độ nơi người dùng chọn. */
public interface ForecastService {

    /** Nơi người dùng đang xem thời tiết, mặc định Hà Nội. */
    UserPlace placeOf(long userId);

    Optional<UserPlace> find(String name);

    void usePlace(long userId, UserPlace place);

    /** 7 ngày tới theo giờ địa phương. Rỗng nếu nguồn lỗi hoặc phần thời tiết đang tắt. */
    List<HourForecast> hours(UserPlace place, ZoneId zone);
}
