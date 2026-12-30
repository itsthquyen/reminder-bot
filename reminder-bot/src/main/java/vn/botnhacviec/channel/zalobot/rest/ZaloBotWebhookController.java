package vn.botnhacviec.channel.zalobot.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.zalobot.ZaloBotConfig;
import vn.botnhacviec.channel.zalobot.ZaloBotProperties;
import vn.botnhacviec.channel.zalobot.ZaloBotUpdate;
import vn.botnhacviec.channel.zalobot.constants.ZaloBotConstants;
import vn.botnhacviec.common.constants.HttpCodes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;

/** Nhận tin từ Zalo Bot. Sai mã bí mật thì trả 403. Trả 200 ngay, xử lý ở luồng khác. */
@RestController
@Conditional(ZaloBotConfig.OnZaloBot.class)
public class ZaloBotWebhookController {

    private static final Logger log = LoggerFactory.getLogger(ZaloBotWebhookController.class);

    private final IncomingMessageHandler conversation;
    private final ExecutorService executor;
    private final byte[] secret;

    public ZaloBotWebhookController(IncomingMessageHandler conversation, @Qualifier("messageExecutor") ExecutorService executor,
            ZaloBotProperties zalo) {
        this.conversation = conversation;
        this.executor = executor;
        this.secret = zalo.webhookSecret().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(ZaloBotConstants.PATH)
    public ResponseEntity<Void> receive(@RequestHeader(value = ZaloBotConstants.SECRET_HEADER, required = false) String header,
            @RequestBody ZaloBotUpdate update) {
        if (header == null || !MessageDigest.isEqual(secret, header.getBytes(StandardCharsets.UTF_8)))
            return ResponseEntity.status(HttpCodes.FORBIDDEN).build();
        update.incoming().ifPresent(message -> executor.submit(() -> handle(message)));
        return ResponseEntity.ok().build();
    }

    private void handle(IncomingMessage message) {
        try {
            conversation.handle(message);
        } catch (RuntimeException e) {
            log.error("Lỗi xử lý tin Zalo Bot", e);
        }
    }
}
