package vn.botnhacviec.reminder.service.impl;

import vn.botnhacviec.reminder.service.ReminderCareService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.config.SchedulerProperties;
import vn.botnhacviec.reminder.domain.DeliveryLog;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.reminder.dto.DeliveryAttempt;
import vn.botnhacviec.reminder.dto.ReminderSent;
import vn.botnhacviec.reminder.repository.DeliveryLogRepository;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.DeliveryRecordService;
import java.time.Duration;
import java.time.Instant;

@Service
public class DeliveryRecordServiceImpl implements DeliveryRecordService {

    private final ReminderRepository reminders;
    private final DeliveryLogRepository logs;
    private final SchedulerProperties scheduling;
    private final TransactionTemplate tx;
    private final ApplicationEventPublisher events;
    private final ReminderCareService care;

    public DeliveryRecordServiceImpl(ReminderRepository reminders, DeliveryLogRepository logs,
            SchedulerProperties scheduling, TransactionTemplate tx, ApplicationEventPublisher events,
            ReminderCareService care) {
        this.care = care;
        this.reminders = reminders;
        this.logs = logs;
        this.scheduling = scheduling;
        this.tx = tx;
        this.events = events;
    }

    @Override
    public Decision<Boolean> record(Delivery job) {
        final boolean ok = job.sent;
        final boolean retry = job.temporary;
        final Instant ne = job.nextEvent;
        final Instant nf = job.nextFire;
        tx.executeWithoutResult(st -> {
            for (DeliveryAttempt a : job.attempts) {
                logs.save(new DeliveryLog(job.reminderId, a.accountId(), job.now, a.success(), a.error()));
            }
            Reminder x = reminders.findById(job.reminderId).orElseThrow();
            if (x.getStatus() != Reminder.Status.SENDING) {
                return; // người dùng đã hủy/sửa trong lúc đang gửi → giữ thay đổi của họ
            }
            if (ok) {
                job.attempts.stream().filter(a -> a.success() && a.accountId() != null).findFirst()
                        .ifPresent(a -> events.publishEvent(new ReminderSent(a.accountId(), job.reminderId)));
                care.sent(x);
                if (ne != null) {
                    x.advanceRecurring(ne, nf, job.now);
                } else {
                    x.markSent(job.now);
                }
            } else if (retry) {
                x.markFailed(job.now.plus(Duration.ofMinutes(1L << Math.min(x.getAttempts(), 5))),
                        scheduling.maxAttempts());
            } else if (ne != null) {
                // Lặp lại nhưng không có kênh nào nhắn được lúc này → bỏ lần này, giữ lịch các lần sau
                x.advanceRecurring(ne, nf, job.now);
            } else {
                x.markFailed(job.now, 1);
            }
        });
        return Decision.next();
    }
}
