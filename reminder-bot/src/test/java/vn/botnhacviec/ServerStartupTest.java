package vn.botnhacviec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import vn.botnhacviec.aihelp.service.AiHelpService;
import vn.botnhacviec.note.client.ClaudeClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Khởi động như trên máy chủ: tắt AI, Zalo và ngân hàng, bật lịch chạy nền.
 * Không dùng TestBeans, vì các bản giả ở đó che mất lỗi thiếu bean.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:startup;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.scheduler.enabled=true",
        "app.telegram.enabled=false",
        "app.zalo.enabled=false",
        "app.ai.enabled=false",
        "app.bank-feed.enabled=false",
        "app.voice-reply.enabled=false",
        "app.notes.data-dir=target/test-data-startup"
})
class ServerStartupTest {

    @Autowired ApplicationContext context;
    @Autowired AiHelpService aiHelp;

    @Test
    void startsWithoutAi() {
        assertThat(context.getBeansOfType(ClaudeClient.class)).isEmpty();
        assertThat(aiHelp.available()).isFalse();
    }

    /** Mỗi gói tự đặt lịch bằng @Scheduled. Thiếu một việc ở đây nghĩa là lời nhắc hoặc bản tin sẽ không bao giờ chạy. */
    @Test
    void everyPeriodicJobIsScheduled() {
        var jobs = context.getBean(ScheduledTaskHolder.class).getScheduledTasks().stream().map(Object::toString).toList();
        assertThat(jobs).anyMatch(j -> j.contains("ReminderDispatchJob.tick")).anyMatch(j -> j.contains("FeatureTickJob.tick"))
                .anyMatch(j -> j.contains("BriefingJob.tick")).anyMatch(j -> j.contains("TeamSummaryJob.tick"));
    }
}
