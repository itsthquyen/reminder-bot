package vn.botnhacviec.note.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.note.client.AnthropicClaudeClient;
import vn.botnhacviec.note.client.ClaudeClient;

/** Bật AI khi AI_ENABLED=true. Không bật thì trợ lý vẫn lưu/tìm ghi chú theo từ khóa. */
@Configuration
public class AssistantConfig {

    @Bean
    @ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
    @ConditionalOnMissingBean(ClaudeClient.class)
    public ClaudeClient claudeClient(AppProperties props) {
        return new AnthropicClaudeClient(props.ai());
    }
}
