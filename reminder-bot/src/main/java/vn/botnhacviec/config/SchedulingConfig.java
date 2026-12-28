package vn.botnhacviec.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Bật việc chạy định kỳ. Mỗi gói tự đặt lịch bằng {@code @Scheduled} trong lớp job của mình.
 * Tắt bằng {@code app.scheduler.enabled=false} (test dùng cách này để tự gọi từng job).
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
