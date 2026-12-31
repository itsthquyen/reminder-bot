package vn.botnhacviec.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Cấu hình chung cho test cả luồng (dùng chung 1 Spring context cho nhanh).
 * Mặc định H2 trong bộ nhớ; đặt TEST_DB_URL / TEST_DB_USER / TEST_DB_PASSWORD để chạy với PostgreSQL thật.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:h2:mem:flow;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1}",
        "spring.datasource.username=${TEST_DB_USER:sa}",
        "spring.datasource.password=${TEST_DB_PASSWORD:}",
        "app.scheduler.enabled=false",
        "app.telegram.enabled=false",
        "app.zalo.enabled=false",
        "app.base-url=https://bot.example.com",
        "app.ai.enabled=false",
        "app.ai.notes=true",
        "app.bank-feed.enabled=true",
        "app.daily.enabled=false",
        // Lời mời chen thêm một tin sau khoản đầu tiên, nên có bài kiểm thử riêng
        "app.autopilot.invite=false",
        "app.prices.pnj-url=",
        "app.prices.stock-url=",
        "app.notes.data-dir=target/test-data"
})
@Import(TestBeans.class)
public abstract class FlowTestBase {
}
