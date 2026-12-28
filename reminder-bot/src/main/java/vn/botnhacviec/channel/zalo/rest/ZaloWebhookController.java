package vn.botnhacviec.channel.zalo.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.IncomingMessageHandler;
import vn.botnhacviec.channel.zalo.ZaloConfig;
import vn.botnhacviec.channel.zalo.ZaloProperties;
import vn.botnhacviec.channel.zalo.ZaloWebhook;
import vn.botnhacviec.channel.zalo.constants.ZaloWebhookApiPatterns;
import vn.botnhacviec.common.constants.HttpCodes;

import java.util.concurrent.ExecutorService;

/** Nhận sự kiện từ Zalo OA. Chữ ký sai → 403. Trả 200 ngay, xử lý ở luồng khác. */
@RestController
@Conditional(ZaloConfig.OnZaloActive.class)
public class ZaloWebhookController {

    private static final Logger log = LoggerFactory.getLogger(ZaloWebhookController.class);

    private final IncomingMessageHandler conversation;
    private final ExecutorService executor;
    private final ObjectMapper json;
    private final ZaloProperties cfg;

    public ZaloWebhookController(IncomingMessageHandler conversation,
                                 @Qualifier("messageExecutor") ExecutorService executor,
                                 ObjectMapper json, ZaloProperties zalo) {
        this.conversation = conversation;
        this.executor = executor;
        this.json = json;
        this.cfg = zalo;
    }

    @PostMapping(ZaloWebhookApiPatterns.PATH)
    public ResponseEntity<Void> receive(@RequestHeader(value = "X-ZEvent-Signature", required = false) String signature,
                                        @RequestBody String body) {
        ZaloWebhook.Event event;
        try {
            event = json.readValue(body, ZaloWebhook.Event.class);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
        if (!ZaloWebhook.verify(signature, cfg.appId(), body, event.timestamp(), cfg.oaSecretKey())) {
            log.warn("Zalo webhook: chữ ký không hợp lệ (sự kiện {})", event.eventName());
            return ResponseEntity.status(HttpCodes.FORBIDDEN).build();
        }
        ZaloWebhook.toIncoming(event).ifPresent(m -> executor.submit(() -> {
            try {
                conversation.handle(m);
            } catch (RuntimeException e) {
                log.error("Lỗi xử lý sự kiện Zalo {}", event.eventName(), e);
            }
        }));
        return ResponseEntity.ok().build();
    }
}
