package vn.botnhacviec.assistant;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.botnhacviec.config.AppProperties;

/** Bật AI khi AI_ENABLED=true. Không bật thì trợ lý vẫn lưu/tìm ghi chú theo từ khóa. */
@Configuration
public class AssistantConfig {

    @Bean
    @ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
    @ConditionalOnMissingBean(ClaudeClient.class)
    ClaudeClient claudeClient(AppProperties props) {
        return new AnthropicClaudeClient(props.ai());
    }
}
