package vn.botnhacviec.weatheralert.service;

import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.weatheralert.domain.RainAlertSetting;
import vn.botnhacviec.weatheralert.domain.RainAlertTime;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Báo sắp mưa trước giờ ra đường. */
public interface RainAlertService {

    Optional<RainAlertSetting> setting(long userId);

    RainAlertSetting change(long userId, Consumer<RainAlertSetting> change);

    List<RainAlertTime> times(long userId);

    RainAlertTime save(RainAlertTime time);

    /** Bỏ mọi giờ thuộc loại này. */
    void clear(long userId, RainAlertTime.Label label);

    /** Nơi xem dự báo cho một lúc ra đường: nơi ghi riêng, nhà, chỗ làm, rồi tới nơi mặc định. */
    UserPlace placeFor(long userId, RainAlertTime time);

    /** Trả về số tin đã gửi. */
    int sendDue();
}
