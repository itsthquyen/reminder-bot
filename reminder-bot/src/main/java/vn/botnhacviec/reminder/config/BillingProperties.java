package vn.botnhacviec.reminder.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Giới hạn của gói miễn phí. */
@ConfigurationProperties(prefix = "app.billing")
public record BillingProperties(
        @DefaultValue("false") boolean enforceLimits,
        @DefaultValue("5") int freePendingReminders,
        @DefaultValue("1") int freeRecurringReminders
) {
}
