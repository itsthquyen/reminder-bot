package vn.botnhacviec.channel.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;

import java.util.List;

/**
 * Long polling: liên tục hỏi Telegram "có tin mới không?". Dùng khi chạy trên máy (không cần domain).
 * Chạy trên một luồng ảo; tắt app thì dừng gọn.
 */
public class TelegramPoller implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);

    private final TelegramApiClient api;
    private final TelegramUpdateHandler handler;
    private volatile boolean running;
    private Thread thread;

    public TelegramPoller(TelegramApiClient api, TelegramUpdateHandler handler) {
        this.api = api;
        this.handler = handler;
    }

    @Override
    public void start() {
        running = true;
        thread = Thread.ofVirtual().name("telegram-poller").start(this::loop);
    }

    @Override
    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void loop() {
        try {
            api.deleteWebhook(); // đang có webhook thì polling sẽ bị Telegram từ chối
        } catch (TelegramApiException e) {
            log.warn("Không xóa được webhook cũ: {}", e.getMessage());
        }
        log.info("Telegram: bắt đầu long polling");
        long offset = 0;
        long backoffMs = 1000;
        while (running) {
            try {
                List<Update> updates = api.getUpdates(offset, TelegramApiClient.POLL_TIMEOUT);
                for (Update u : updates) {
                    offset = Math.max(offset, u.updateId() + 1);
                    handler.handle(u);
                }
                backoffMs = 1000;
            } catch (TelegramApiException e) {
                if (!running) {
                    break;
                }
                if (e.errorCode() == 401 || e.errorCode() == 404) {
                    log.error("Telegram từ chối token (sai TELEGRAM_BOT_TOKEN?): {}. Dừng polling.", e.getMessage());
                    running = false;
                    break;
                }
                if (e.errorCode() == 409) {
                    log.warn("Telegram báo xung đột: đang có nơi khác chạy bot này (máy khác hoặc webhook). {}", e.getMessage());
                } else {
                    log.warn("Lỗi polling, thử lại sau {} giây: {}", backoffMs / 1000, e.getMessage());
                }
                sleep(backoffMs);
                backoffMs = Math.min(backoffMs * 2, 60_000);
            }
        }
        log.info("Telegram: đã dừng long polling");
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            running = false;
        }
    }
}
