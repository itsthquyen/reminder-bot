package vn.botnhacviec.channel.zalo.job;

import org.springframework.scheduling.annotation.Scheduled;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;

/** Làm mới token Zalo mỗi 30 phút. ZaloConfig chỉ tạo job này khi Zalo được bật. */
public class ZaloTokenJob {

    private final ZaloTokenService tokens;

    public ZaloTokenJob(ZaloTokenService tokens) {
        this.tokens = tokens;
    }

    @Scheduled(fixedDelayString = "30m", initialDelayString = "40s")
    public void tick() {
        tokens.refreshSafely();
    }
}
