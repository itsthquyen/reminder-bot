package vn.botnhacviec.language.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.botnhacviec.language.utils.VietnameseTimeParser;

@Configuration
public class LanguageConfig {

    @Bean
    public VietnameseTimeParser vietnameseTimeParser() {
        return new VietnameseTimeParser();
    }
}
