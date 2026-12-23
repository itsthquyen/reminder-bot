package vn.botnhacviec.healthmetric.service;

import vn.botnhacviec.healthmetric.constants.HealthMetricKind;
import vn.botnhacviec.healthmetric.domain.HealthMetric;
import vn.botnhacviec.healthmetric.domain.HealthSetting;
import vn.botnhacviec.user.dto.UserContext;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Ghi và đọc số đo. Không đánh giá sức khỏe. */
public interface HealthMetricService {

    HealthMetric add(long userId, HealthMetricKind kind, String value, String person, long measuredAt);

    Optional<HealthMetric> find(long userId, long id);

    HealthMetric change(HealthMetric metric, Consumer<HealthMetric> change);

    void remove(HealthMetric metric);

    /** Cũ trước, mới sau. person null là của mình; kind null là mọi loại. */
    List<HealthMetric> between(long userId, HealthMetricKind kind, String person, long from, long until);

    HealthSetting setting(long userId);

    HealthSetting changeSetting(long userId, Consumer<HealthSetting> change);

    /** Đặt lịch nhắc uống nước, thay lịch cũ. Trả về false nếu đã quá số lịch cho phép. */
    boolean remindWater(UserContext context, int everyHours);

    void stopWaterReminder(UserContext context);
}
