package vn.botnhacviec.channel.zalo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.channel.zalo.constants.ZaloConfigMessages;
import vn.botnhacviec.channel.zalo.constants.ZaloWebhookApiPatterns;
import vn.botnhacviec.channel.zalo.job.ZaloTokenJob;
import vn.botnhacviec.channel.zalo.repository.PlatformTokenRepository;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.channel.zalo.service.impl.ZaloTokenServiceImpl;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.AppProperties;

/** Bật Zalo khi ZALO_ENABLED=true và có ZALO_APP_ID, ZALO_APP_SECRET. */
@Configuration
@Conditional(ZaloConfig.OnZaloActive.class)
public class ZaloConfig {

    private static final Logger log = LoggerFactory.getLogger(ZaloConfig.class);

    public ZaloConfig(AppProperties props, ZaloProperties zalo) {
        if (zalo.oaSecretKey() == null || zalo.oaSecretKey().isBlank()) {
            throw new IllegalStateException(ZaloConfigMessages.ZALO_ENABLED_TRUE_CAN_OA);
        }
        log.info("Zalo OA: đã bật. Webhook: {}{}", props.baseUrl(), ZaloWebhookApiPatterns.PATH);
    }

    @Bean
    public ZaloApiClient zaloApiClient(RestClient.Builder builder, ZaloProperties zalo) {
        return new ZaloApiClient(builder, zalo.apiUrl(), zalo.oauthUrl(), zalo.appId(), zalo.appSecret());
    }

    @Bean
    public ZaloTokenService zaloTokenService(PlatformTokenRepository repo, ZaloApiClient api, TimeProvider time,
                                      TransactionTemplate tx) {
        return new ZaloTokenServiceImpl(repo, api, time, tx);
    }

    @Bean
    public ZaloTokenJob zaloTokenJob(ZaloTokenService tokens) {
        return new ZaloTokenJob(tokens);
    }

    @Bean
    public ZaloAdapter zaloAdapter(ZaloApiClient api, ZaloTokenService tokens, ZaloProperties zalo) {
        return new ZaloAdapter(api, tokens, zalo.messagingWindow());
    }

    public static class OnZaloActive implements Condition {
        @Override
        public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata md) {
            var env = ctx.getEnvironment();
            return env.getProperty("app.zalo.enabled", Boolean.class, false)
                    && !env.getProperty("app.zalo.app-id", "").isBlank()
                    && !env.getProperty("app.zalo.app-secret", "").isBlank();
        }
    }
}
