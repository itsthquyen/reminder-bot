package vn.botnhacviec.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class CoreConfig {

    /** Đồng hồ hệ thống (UTC). Test có thể thay bằng đồng hồ giả. */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public VietnameseTimeParser vietnameseTimeParser() {
        return new VietnameseTimeParser();
    }

    /** Luồng ảo để xử lý tin nhắn webhook mà không chặn request. */
    @Bean(destroyMethod = "close")
    public ExecutorService messageExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
