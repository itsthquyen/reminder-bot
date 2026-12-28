package vn.botnhacviec.channel.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import vn.botnhacviec.channel.constants.ChannelLimits;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.common.constants.HttpCodes;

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
        long backoffMs = ChannelLimits.FIRST_BACKOFF_MS;
        while (running) {
            try {
                List<Update> updates = api.getUpdates(offset, TelegramApiClient.POLL_TIMEOUT);
                for (Update u : updates) {
                    offset = Math.max(offset, u.updateId() + 1);
                    handler.handle(u);
                }
                backoffMs = ChannelLimits.FIRST_BACKOFF_MS;
            } catch (TelegramApiException e) {
                if (!running) {
                    break;
                }
                if (e.errorCode() == HttpCodes.UNAUTHORIZED || e.errorCode() == HttpCodes.NOT_FOUND) {
                    log.error("Telegram từ chối token (sai TELEGRAM_BOT_TOKEN?): {}. Dừng polling.", e.getMessage());
                    running = false;
                    break;
                }
                if (e.errorCode() == HttpCodes.CONFLICT) {
                    log.warn("Telegram báo xung đột: đang có nơi khác chạy bot này (máy khác hoặc webhook). {}", e.getMessage());
                } else {
                    log.warn("Lỗi polling, thử lại sau {} giây: {}", backoffMs / 1000, e.getMessage());
                }
                sleep(backoffMs);
                backoffMs = Math.min(backoffMs * 2, ChannelLimits.MAX_BACKOFF_MS);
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
