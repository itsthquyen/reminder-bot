package vn.botnhacviec.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** Nhịp quét lời nhắc và việc định kỳ. */
@ConfigurationProperties(prefix = "app.scheduler")
public record SchedulerProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("30s") Duration pollInterval,
        @DefaultValue("50") int batchSize,
        @DefaultValue("3") int maxAttempts,
        @DefaultValue("5m") Duration stuckAfter
) {
}
