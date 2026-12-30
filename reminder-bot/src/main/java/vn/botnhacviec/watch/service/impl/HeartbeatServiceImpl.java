package vn.botnhacviec.watch.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.watch.constants.WatchConstants;
import vn.botnhacviec.watch.repository.BackupLogRepository;
import vn.botnhacviec.watch.service.HeartbeatService;

import java.net.http.HttpClient;
import java.util.Arrays;
import java.util.Optional;

@Service
public class HeartbeatServiceImpl implements HeartbeatService {

    private static final Logger log = LoggerFactory.getLogger(HeartbeatServiceImpl.class);

    private final BackupLogRepository backups;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final RestClient http;
    private final String url;
    private final String backupUrl;

    public HeartbeatServiceImpl(BackupLogRepository backups, ChannelRegistry channels, TimeProvider time, RestClient.Builder builder,
            @Value("${app.heartbeat.url:}") String url, @Value("${app.heartbeat.backup-url:}") String backupUrl) {
        this.backups = backups;
        this.channels = channels;
        this.time = time;
        this.url = url;
        this.backupUrl = backupUrl;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(WatchConstants.TIMEOUT).build());
        factory.setReadTimeout(WatchConstants.TIMEOUT);
        this.http = builder.clone().requestFactory(factory).build();
    }

    @Override
    public boolean healthy() {
        try {
            backups.findLast();
            return Arrays.stream(Channel.values()).map(channels::get).flatMap(Optional::stream).allMatch(ChannelAdapter::reachable);
        } catch (RuntimeException e) {
            log.warn("Kiểm tra sức khỏe lỗi: {}", e.getClass().getSimpleName());
            return false;
        }
    }

    @Override
    public boolean backedUp() {
        try {
            return backups.findLast().filter(at -> at.isAfter(time.now().minus(WatchConstants.MAX_BACKUP_AGE))).isPresent();
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public void beat() {
        if (!url.isBlank()) ping(url, healthy());
        if (!backupUrl.isBlank()) ping(backupUrl, backedUp());
    }

    /** Đường dẫn là bí mật nên không ghi vào nhật ký. */
    private void ping(String address, boolean ok) {
        try {
            http.get().uri(ok ? address : address + WatchConstants.FAIL_SUFFIX).retrieve().toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn("Không báo được nhịp cho dịch vụ giám sát: {}", e.getClass().getSimpleName());
        }
    }
}
