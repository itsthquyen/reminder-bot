package vn.botnhacviec.channel.zalobot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.channel.zalobot.constants.ZaloBotConstants;
import vn.botnhacviec.config.AppProperties;

/** Bật khi ZALO_BOT_ENABLED=true và có ZALO_BOT_TOKEN. */
@Configuration
@Conditional(ZaloBotConfig.OnZaloBot.class)
public class ZaloBotConfig {

    private static final Logger log = LoggerFactory.getLogger(ZaloBotConfig.class);

    private final AppProperties props;
    private final ZaloBotProperties zalo;

    public ZaloBotConfig(AppProperties props, ZaloBotProperties zalo) {
        int length = zalo.webhookSecret() == null ? 0 : zalo.webhookSecret().length();
        if (length < ZaloBotConstants.MIN_SECRET || length > ZaloBotConstants.MAX_SECRET) throw new IllegalStateException(ZaloBotConstants.MISSING_SECRET);
        if (!props.baseUrl().startsWith("https://")) throw new IllegalStateException(ZaloBotConstants.NEEDS_HTTPS);
        this.props = props;
        this.zalo = zalo;
    }

    @Bean
    public ZaloBotApiClient zaloBotApiClient(RestClient.Builder builder) {
        return new ZaloBotApiClient(builder, zalo.apiUrl(), zalo.token());
    }

    @Bean
    public ZaloBotAdapter zaloBotAdapter(ZaloBotApiClient api) {
        return new ZaloBotAdapter(api);
    }

    /** Lỗi ở đây không được làm bot dừng: Telegram vẫn phải chạy. */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady(ApplicationReadyEvent event) {
        var api = event.getApplicationContext().getBean(ZaloBotApiClient.class);
        try {
            log.info("✅ Zalo Bot: đã kết nối {}", api.accountName());
            api.setWebhook(props.baseUrl().replaceAll("/+$", "") + ZaloBotConstants.PATH, zalo.webhookSecret());
        } catch (ZaloBotApiException e) {
            log.error("❌ Zalo Bot: không kết nối được ({}). Kiểm tra ZALO_BOT_TOKEN.", e.getMessage());
        }
    }

    public static class OnZaloBot implements Condition {
        @Override
        public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata md) {
            var env = ctx.getEnvironment();
            return env.getProperty("app.zalo-bot.enabled", Boolean.class, false) && !env.getProperty("app.zalo-bot.token", "").isBlank();
        }
    }
}
