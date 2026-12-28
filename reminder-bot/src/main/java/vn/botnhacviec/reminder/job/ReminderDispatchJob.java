package vn.botnhacviec.reminder.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.SchedulerProperties;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;

import java.time.Instant;
import java.util.List;

/**
 * Mỗi lần chạy: (1) trả các nhắc bị kẹt về hàng đợi, (2) "nhận" các nhắc đến hạn bằng
 * SELECT … FOR UPDATE SKIP LOCKED và chuyển sang SENDING, (3) gửi từng nhắc.
 * Mọi trạng thái nằm trong DB nên khởi động lại server không mất nhắc.
 */
@Component
public class ReminderDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(ReminderDispatchJob.class);
    private static final int MAX_ROUNDS = 20;

    private final ReminderRepository reminders;
    private final ReminderDeliveryService delivery;
    private final TimeProvider time;
    private final SchedulerProperties scheduling;
    private final TransactionTemplate tx;

    public ReminderDispatchJob(ReminderRepository reminders, ReminderDeliveryService delivery, TimeProvider time,
                             SchedulerProperties scheduling, TransactionTemplate tx) {
        this.reminders = reminders;
        this.delivery = delivery;
        this.time = time;
        this.scheduling = scheduling;
        this.tx = tx;
    }

    /** Một vòng quét. Trả về số nhắc đã xử lý. */
    @Scheduled(fixedDelayString = "${app.scheduler.poll-interval:30s}", initialDelayString = "5s")
    public int tick() {
        releaseStuck();
        int total = 0;
        int batch = scheduling.batchSize();
        for (int round = 0; round < MAX_ROUNDS; round++) {
            List<Long> ids = claimDue(batch);
            for (Long id : ids) {
                try {
                    delivery.deliver(id);
                } catch (RuntimeException e) {
                    log.error("Lỗi khi xử lý nhắc {}", id, e);
                }
            }
            total += ids.size();
            if (ids.size() < batch) {
                break;
            }
        }
        if (total > 0) {
            log.info("Đã xử lý {} nhắc", total);
        }
        return total;
    }

    public List<Long> claimDue(int batch) {
        return tx.execute(s -> {
            Instant now = time.now();
            List<Reminder> due = reminders.lockDue(Reminder.Status.PENDING, now, Limit.of(batch));
            due.forEach(r -> r.claim(now));
            return due.stream().map(Reminder::getId).toList();
        });
    }

    public void releaseStuck() {
        Integer n = tx.execute(s -> reminders.releaseStuck(Reminder.Status.SENDING, Reminder.Status.PENDING,
                time.now().minus(scheduling.stuckAfter())));
        if (n != null && n > 0) {
            log.warn("Đưa {} nhắc bị kẹt về hàng đợi", n);
        }
    }
}
