package vn.botnhacviec.channel.telegram;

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
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.telegram.constants.TelegramConfigMessages;
import vn.botnhacviec.channel.telegram.constants.TelegramConfigPatterns;
import vn.botnhacviec.channel.telegram.constants.TelegramWebhookApiPatterns;
import vn.botnhacviec.config.AppProperties;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bật Telegram khi {@code app.telegram.enabled=true} và có token. Thiếu token thì app vẫn chạy
 * (chỉ không có bot Telegram) và ghi cảnh báo.
 */
@Configuration
@Conditional(TelegramConfig.OnTelegramActive.class)
public class TelegramConfig {

    private static final Logger log = LoggerFactory.getLogger(TelegramConfig.class);

    /** Menu lệnh hiện trong Telegram (tự đăng ký khi khởi động). */
    public static final List<Map<String, String>> COMMANDS = List.of(
            Map.of("command", "menu", "description", TelegramConfigMessages.BANG_NUT_BAM_NHANH),
            Map.of("command", "plan", "description", TelegramConfigMessages.KE_HOACH),
            Map.of("command", "list", "description", TelegramConfigMessages.XEM_VIEC_SAP_TOI),
            Map.of("command", "xoa", "description", TelegramConfigMessages.XOA_NHAC_VD_2),
            Map.of("command", "sua", "description", TelegramConfigMessages.DOI_GIO_VD_SUA_2),
            Map.of("command", "ghichu", "description", TelegramConfigMessages.XEM_GHI_CHU_DA_LUU),
            Map.of("command", "hoc", "description", TelegramConfigMessages.DAY_BOT_CACH_NOI_RIENG),
            Map.of("command", "pin", "description", TelegramConfigMessages.BAO_MAT_TAI_KHOAN_BANG),
            Map.of("command", "khoa", "description", TelegramConfigMessages.KHOA_CHAT_VA_PHIEN_WEB),
            Map.of("command", "privacy", "description", TelegramConfigMessages.CHINH_SACH_RIENG_TU_VA),
            Map.of("command", "sotay", "description", TelegramConfigMessages.BO_NHO_DU_AN_HOA),
            Map.of("command", "chitieu", "description", TelegramConfigMessages.GHI_THU_CHI_VA_XEM),
            Map.of("command", "thu", "description", TelegramConfigMessages.THU_MOT_CAU_MA_KHONG),
            Map.of("command", "dahoc", "description", TelegramConfigMessages.XEM_CAC_MAU_DA_HOC),
            Map.of("command", "quen", "description", TelegramConfigMessages.QUEN_MOT_MAU_DA_HOC),
            Map.of("command", "tim", "description", TelegramConfigMessages.TIM_GHI_CHU_VD_WIFI),
            Map.of("command", "hoi", "description", TelegramConfigMessages.HOI_TRO_LY_VD_PASS),
            Map.of("command", "dangnhap", "description", TelegramConfigMessages.MO_DASHBOARD_TREN_WEB),
            Map.of("command", "tudong", "description", TelegramConfigMessages.BAT_TAT_VIEC_TU_LAM),
            Map.of("command", "caidat", "description", TelegramConfigMessages.XEM_CAI_DAT),
            Map.of("command", "tomtat", "description", TelegramConfigMessages.GIO_TOM_TAT_BUOI_SANG),
            Map.of("command", "yenlang", "description", TelegramConfigMessages.GIO_KHONG_LAM_PHIEN_VD),
            Map.of("command", "help", "description", TelegramConfigMessages.HUONG_DAN_CACH_NHAN));

    private final AppProperties props;
    private final TelegramProperties telegram;

    public TelegramConfig(AppProperties props, TelegramProperties telegram) {
        this.props = props;
        this.telegram = telegram;
        if (telegram.webhookMode()) {
            if (telegram.webhookSecret() == null || !TelegramConfigPatterns.VALID_SECRET.matcher(telegram.webhookSecret()).matches()) {
                throw new IllegalStateException(TelegramConfigMessages.TELEGRAM_MODE_WEBHOOK_CAN_SECRET);
            }
            if (!props.baseUrl().startsWith("https://")) {
                throw new IllegalStateException(TelegramConfigMessages.TELEGRAM_MODE_WEBHOOK_CAN_APP);
            }
        }
    }

    @Bean
    public TelegramApiClient telegramApiClient(RestClient.Builder builder) {
        return new TelegramApiClient(builder, telegram.apiUrl(), telegram.token());
    }

    @Bean
    public TelegramAdapter telegramAdapter(TelegramApiClient api) {
        return new TelegramAdapter(api, props.baseUrl());
    }

    @Bean
    public TelegramUpdateHandler telegramUpdateHandler(IncomingMessageHandler conversation) {
        return new TelegramUpdateHandler(conversation);
    }

    @Bean
    @Conditional(OnPolling.class)
    public TelegramPoller telegramPoller(TelegramApiClient api, TelegramUpdateHandler handler) {
        return new TelegramPoller(api, handler);
    }

    /** Khi app sẵn sàng: kiểm tra token, đăng ký menu lệnh, (webhook) đăng ký URL với Telegram. */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady(ApplicationReadyEvent e) {
        TelegramApiClient api = e.getApplicationContext().getBean(TelegramApiClient.class);
        try {
            var me = api.getMe();
            log.info("✅ Telegram: đã kết nối bot @{}", me.username());
            api.setMyCommands(COMMANDS);
            if (props.baseUrl().startsWith("https://")) {
                // Telegram chỉ cho Mini App chạy trên https
                api.setMenuWebApp(TelegramConfigMessages.MO_APP, props.baseUrl().replaceAll("/+$", "") + "/app/");
                log.info("✅ Telegram: nút menu mở dashboard (Mini App)");
            }
            if (telegram.webhookMode()) {
                String url = props.baseUrl().replaceAll("/+$", "") + TelegramWebhookApiPatterns.PATH;
                api.setWebhook(url, telegram.webhookSecret());
                log.info("✅ Telegram: đã đăng ký webhook {}", url);
            }
        } catch (TelegramApiException ex) {
            log.error("❌ Telegram: không kết nối được ({}). Kiểm tra TELEGRAM_BOT_TOKEN và mạng.", ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ điều kiện bật

    public static class OnTelegramActive implements Condition {
        private static final AtomicBoolean WARNED = new AtomicBoolean();

        @Override
        public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata md) {
            var env = ctx.getEnvironment();
            boolean enabled = env.getProperty("app.telegram.enabled", Boolean.class, true);
            String token = env.getProperty("app.telegram.token", "");
            if (enabled && token.isBlank() && WARNED.compareAndSet(false, true)) {
                LoggerFactory.getLogger(TelegramConfig.class)
                        .warn(TelegramConfigMessages.CHUA_CO_TELEGRAM_BOT_TOKEN);
            }
            return enabled && !token.isBlank();
        }
    }

    public static class OnWebhook implements Condition {
        @Override
        public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata md) {
            return "webhook".equalsIgnoreCase(ctx.getEnvironment().getProperty("app.telegram.mode", "polling"));
        }
    }

    public static class OnPolling implements Condition {
        @Override
        public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata md) {
            return !new OnWebhook().matches(ctx, md);
        }
    }
}
