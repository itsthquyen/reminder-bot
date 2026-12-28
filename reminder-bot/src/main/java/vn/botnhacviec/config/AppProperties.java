package vn.botnhacviec.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Cấu hình dùng chung cho mọi gói. Phần riêng của từng gói nằm trong ...Properties của gói đó. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("http://localhost:8080") String baseUrl,
        @DefaultValue("Asia/Ho_Chi_Minh") String defaultTimezone,
        String adminKey
) {
}
