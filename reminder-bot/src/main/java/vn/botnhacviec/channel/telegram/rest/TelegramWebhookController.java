package vn.botnhacviec.channel.telegram.rest;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.channel.telegram.TelegramConfig;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.channel.telegram.TelegramProperties;
import vn.botnhacviec.channel.telegram.TelegramUpdateHandler;
import vn.botnhacviec.channel.telegram.constants.TelegramWebhookApiPatterns;
import vn.botnhacviec.common.constants.HttpCodes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;

/**
 * Nhận update qua webhook (chạy trên server có HTTPS). Chỉ được tạo khi có token và {@code TELEGRAM_MODE=webhook}.
 * Mọi request phải có header secret đúng, nếu không trả 403.
 */
@RestController
@Conditional({TelegramConfig.OnTelegramActive.class, TelegramConfig.OnWebhook.class})
public class TelegramWebhookController {

    private final TelegramUpdateHandler handler;
    private final ExecutorService executor;
    private final byte[] secret;

    public TelegramWebhookController(TelegramUpdateHandler handler,
                                     @Qualifier("messageExecutor") ExecutorService executor,
                                     TelegramProperties telegram) {
        this.handler = handler;
        this.executor = executor;
        this.secret = telegram.webhookSecret().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(TelegramWebhookApiPatterns.PATH)
    public ResponseEntity<Void> receive(@RequestHeader(value = TelegramWebhookApiPatterns.SECRET_HEADER, required = false) String header,
                                        @RequestBody Update update) {
        if (header == null || !MessageDigest.isEqual(secret, header.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpCodes.FORBIDDEN).build();
        }
        // Trả 200 ngay, xử lý ở luồng khác để Telegram không gửi lại
        executor.submit(() -> handler.handle(update));
        return ResponseEntity.ok().build();
    }
}
