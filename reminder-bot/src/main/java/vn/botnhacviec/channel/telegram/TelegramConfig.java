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
import vn.botnhacviec.channel.telegram.rest.TelegramWebhookController;
import vn.botnhacviec.config.AppProperties;
import vn.botnhacviec.conversation.service.ConversationService;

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
    private static final String SECRET_CHARS = "[A-Za-z0-9_-]{16,256}";

    /** Menu lệnh hiện trong Telegram (tự đăng ký khi khởi động). */
    public static final List<Map<String, String>> COMMANDS = List.of(
            Map.of("command", "menu", "description", "Bảng nút bấm nhanh"),
            Map.of("command", "list", "description", "Xem việc sắp tới"),
            Map.of("command", "xoa", "description", "Xóa nhắc, vd: /xoa 2"),
            Map.of("command", "sua", "description", "Đổi giờ, vd: /sua 2 9h"),
            Map.of("command", "ghichu", "description", "Xem ghi chú đã lưu"),
            Map.of("command", "hoc", "description", "Dạy bot cách nói riêng"),
            Map.of("command", "pin", "description", "Bảo mật tài khoản bằng PIN trên web"),
            Map.of("command", "khoa", "description", "Khóa chat và phiên web"),
            Map.of("command", "privacy", "description", "Chính sách riêng tư và hướng dẫn xóa dữ liệu"),
            Map.of("command", "sotay", "description", "Bộ nhớ, dự án, hóa đơn, tiết kiệm và thói quen"),
            Map.of("command", "chitieu", "description", "Ghi thu chi và xem tổng theo ngày, tháng hoặc chuyến"),
            Map.of("command", "thu", "description", "Thử một câu mà không tạo dữ liệu"),
            Map.of("command", "dahoc", "description", "Xem các mẫu đã học"),
            Map.of("command", "quen", "description", "Quên một mẫu đã học"),
            Map.of("command", "tim", "description", "Tìm ghi chú, vd: /tim wifi"),
            Map.of("command", "hoi", "description", "Hỏi trợ lý, vd: /hoi pass wifi nhà Nam"),
            Map.of("command", "dangnhap", "description", "Mở dashboard trên web"),
            Map.of("command", "caidat", "description", "Xem cài đặt"),
            Map.of("command", "tomtat", "description", "Giờ tóm tắt buổi sáng, vd: /tomtat 07:00"),
            Map.of("command", "yenlang", "description", "Giờ không làm phiền, vd: /yenlang 23:00-06:00"),
            Map.of("command", "help", "description", "Hướng dẫn cách nhắn"));

    private final AppProperties props;

    public TelegramConfig(AppProperties props) {
        this.props = props;
        AppProperties.Telegram t = props.telegram();
        if (t.webhookMode()) {
            if (t.webhookSecret() == null || !t.webhookSecret().matches(SECRET_CHARS)) {
                throw new IllegalStateException("TELEGRAM_MODE=webhook cần TELEGRAM_WEBHOOK_SECRET dài 16-256 ký tự "
                        + "(chỉ gồm A-Z, a-z, 0-9, _ và -)");
            }
            if (!props.baseUrl().startsWith("https://")) {
                throw new IllegalStateException("TELEGRAM_MODE=webhook cần APP_BASE_URL bắt đầu bằng https://");
            }
        }
    }

    @Bean
    public TelegramApiClient telegramApiClient(RestClient.Builder builder) {
        return new TelegramApiClient(builder, props.telegram().apiUrl(), props.telegram().token());
    }

    @Bean
    public TelegramAdapter telegramAdapter(TelegramApiClient api) {
        return new TelegramAdapter(api);
    }

    @Bean
    public TelegramUpdateHandler telegramUpdateHandler(ConversationService conversation) {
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
                api.setMenuWebApp("📱 Mở app", props.baseUrl().replaceAll("/+$", "") + "/app/");
                log.info("✅ Telegram: nút menu mở dashboard (Mini App)");
            }
            if (props.telegram().webhookMode()) {
                String url = props.baseUrl().replaceAll("/+$", "") + TelegramWebhookController.PATH;
                api.setWebhook(url, props.telegram().webhookSecret());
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
                        .warn("⚠️ Chưa có TELEGRAM_BOT_TOKEN → bot Telegram chưa chạy. Xem README mục 'Chạy trên máy'.");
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
