package vn.botnhacviec.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.zalo.service.ZaloTokenService;
import vn.botnhacviec.feature.job.FeatureTickJob;
import vn.botnhacviec.reminder.job.ReminderDispatchJob;
import vn.botnhacviec.team.service.TeamSummaryService;

import java.time.Duration;

/**
 * Đăng ký các việc chạy định kỳ. Tắt bằng {@code app.scheduler.enabled=false} (test dùng cách này
 * để tự gọi {@link ReminderDispatchJob#tick()}).
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig implements SchedulingConfigurer {

    private final ReminderDispatchJob reminderScheduler;
    private final BriefingService digestJob;
    private final TeamSummaryService teamJobs;
    private final FeatureTickJob features;
    private final AppProperties props;
    private final ObjectProvider<ZaloTokenService> zaloTokens;

    public SchedulingConfig(ReminderDispatchJob reminderScheduler, BriefingService digestJob, TeamSummaryService teamJobs,
                            FeatureTickJob features,                             AppProperties props, ObjectProvider<ZaloTokenService> zaloTokens) {
        this.reminderScheduler = reminderScheduler;
        this.digestJob = digestJob;
        this.teamJobs = teamJobs;
        this.props = props;
        this.features = features;
        this.zaloTokens = zaloTokens;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(new FixedDelayTask(reminderScheduler::tick,
                props.scheduler().pollInterval(), Duration.ofSeconds(5)));
        registrar.addFixedDelayTask(new FixedDelayTask(digestJob::run,
                Duration.ofMinutes(1), Duration.ofSeconds(20)));
        registrar.addFixedDelayTask(new FixedDelayTask(features::tick,
                props.scheduler().pollInterval(), Duration.ofSeconds(15)));
        registrar.addFixedDelayTask(new FixedDelayTask(teamJobs::run,
                Duration.ofMinutes(1), Duration.ofSeconds(30)));
        // Zalo OA (nếu bật): làm mới token mỗi 30 phút
        zaloTokens.ifAvailable(z -> registrar.addFixedDelayTask(new FixedDelayTask(z::refreshSafely,
                Duration.ofMinutes(30), Duration.ofSeconds(40))));
    }
}
