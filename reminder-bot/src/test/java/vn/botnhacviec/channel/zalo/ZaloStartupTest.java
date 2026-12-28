package vn.botnhacviec.channel.zalo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import vn.botnhacviec.channel.zalo.job.ZaloTokenJob;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.support.FlowTestBase;

import static org.assertj.core.api.Assertions.assertThat;

/** Bật Zalo thì ứng dụng vẫn khởi động đủ. Máy chủ đang tắt Zalo nên lỗi ở đây sẽ không lộ ra nơi khác. */
@TestPropertySource(properties = {"app.zalo.enabled=true", "app.zalo.app-id=1", "app.zalo.app-secret=thu", "app.zalo.oa-secret-key=thu"})
class ZaloStartupTest extends FlowTestBase {

    @Autowired ZaloTokenService tokens;
    @Autowired ZaloTokenJob job;

    @Test
    void startsWithZaloOn() {
        assertThat(tokens).isNotNull();
        assertThat(job).isNotNull();
    }
}
