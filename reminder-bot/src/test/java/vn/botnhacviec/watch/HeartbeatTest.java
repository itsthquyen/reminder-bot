package vn.botnhacviec.watch;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.watch.repository.BackupLogRepository;
import vn.botnhacviec.watch.service.impl.HeartbeatServiceImpl;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** Nhịp báo ra ngoài: chạy tốt thì ping, sao lưu ngừng thì báo hỏng, dịch vụ giám sát chết thì bot vẫn chạy. */
class HeartbeatTest extends FlowTestBase {

    private static final Instant NOW = Instant.parse("2026-11-04T05:00:00Z");

    @Autowired BackupLogRepository backups;
    @Autowired ChannelRegistry channels;
    @Autowired TimeProvider time;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    private final List<String> pings = new CopyOnWriteArrayList<>();
    private HttpServer server;

    @BeforeEach
    void start() throws Exception {
        clock.set(NOW);
        db.update("delete from backup_log");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            pings.add(exchange.getRequestURI().getPath());
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private HeartbeatServiceImpl service() {
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        return new HeartbeatServiceImpl(backups, channels, time, RestClient.builder(), base + "/bot", base + "/sao-luu");
    }

    private void backupAt(Duration ago) {
        db.update("insert into backup_log(finished_at) values(?)", NOW.minus(ago).atOffset(ZoneOffset.UTC));
    }

    @Test
    void pingsBothWhenEverythingWorks() {
        backupAt(Duration.ofHours(20));
        service().beat();
        assertThat(pings).containsExactly("/bot", "/sao-luu");
    }

    @Test
    void reportsFailureWhenBackupIsMissingOrOld() {
        service().beat();
        backupAt(Duration.ofHours(27));
        service().beat();
        assertThat(pings).containsExactly("/bot", "/sao-luu/fail", "/bot", "/sao-luu/fail");
    }

    @Test
    void keepsRunningWhenTheMonitorIsDown() {
        var service = service();
        server.stop(0);
        service.beat();
        assertThat(service.healthy()).isTrue();
    }
}
