package vn.botnhacviec.reminder.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.reminder.constants.ReminderCareConstants;
import vn.botnhacviec.reminder.constants.ReminderDeliveryMessages;
import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.reminder.dto.DeliveryAttempt;
import vn.botnhacviec.reminder.service.DeliveryPreparationService;
import vn.botnhacviec.reminder.service.DeliveryRecordService;
import vn.botnhacviec.reminder.service.DeliverySendingService;
import vn.botnhacviec.reminder.service.MergedReminderService;
import vn.botnhacviec.reminder.service.ReminderAlone;
import vn.botnhacviec.reminder.service.ReminderEcho;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReminderDeliveryServiceImpl implements ReminderDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(ReminderDeliveryServiceImpl.class);

    private final DeliveryPreparationService preparation;
    private final DeliverySendingService sending;
    private final DeliveryRecordService records;
    private final MergedReminderService merged;
    private final ReminderAlone alone;
    private final ReminderEcho echo;

    public ReminderDeliveryServiceImpl(DeliveryPreparationService preparation, DeliverySendingService sending, DeliveryRecordService records,
            MergedReminderService merged, ReminderAlone alone, ReminderEcho echo) {
        this.preparation = preparation;
        this.sending = sending;
        this.records = records;
        this.merged = merged;
        this.alone = alone;
        this.echo = echo;
    }

    @Override
    public void deliver(long reminderId) {
        Delivery job = new Delivery(reminderId);
        if (preparation.ready(job)) finish(job);
    }

    private void finish(Delivery job) {
        send(job);
        records.record(job);
    }

    /** Gửi qua chat rồi hiện thêm trên trình duyệt đã bật. Lỗi mạng tạm thời thì đợi lần thử lại, để không báo hai lần. */
    private void send(Delivery job) {
        sending.send(job);
        if (!job.sent && job.temporary) return;
        if (echo.echo(job.user.getId(), job.msg.text()) && !job.sent) {
            job.attempts.add(new DeliveryAttempt(null, true, ReminderDeliveryMessages.SENT_BY_BROWSER));
            job.sent = true;
        }
    }

    @Override
    public void deliverAll(List<Long> reminderIds) {
        Map<String, List<Delivery>> together = new LinkedHashMap<>();
        for (Long id : reminderIds) safely(id, () -> {
            Delivery job = new Delivery(id);
            if (preparation.ready(job)) together.computeIfAbsent(groupOf(job), k -> new ArrayList<>()).add(job);
        });
        for (var group : together.values()) for (int from = 0; from < group.size(); from += ReminderCareConstants.MAX_MERGED)
            sendTogether(group.subList(from, Math.min(group.size(), from + ReminderCareConstants.MAX_MERGED)));
    }

    /** Cùng người nhận, cùng kênh thì chung một nhóm. Việc phải gửi riêng có nhóm của mình. */
    private String groupOf(Delivery job) {
        boolean single = job.r.getGroupTaskId() != null || job.r.getDebtId() != null || alone.alone(job.user.getId(), job.reminderId);
        return single ? "r" + job.reminderId : "u" + job.user.getId() + ":" + job.r.getTargetAccountId();
    }

    private void sendTogether(List<Delivery> jobs) {
        Delivery first = jobs.getFirst();
        if (jobs.size() == 1) {
            safely(first.reminderId, () -> finish(first));
            return;
        }
        safely(first.reminderId, () -> {
            first.msg = merged.compose(jobs.stream().map(j -> j.r).toList(), first.user);
            send(first);
        });
        for (Delivery job : jobs) safely(job.reminderId, () -> {
            job.attempts = first.attempts;
            job.sent = first.sent;
            job.temporary = first.temporary;
            records.record(job);
        });
    }

    /** Một lời nhắc lỗi không làm hỏng các lời nhắc khác trong lượt. */
    private static void safely(long id, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException e) {
            log.error("Lỗi khi xử lý nhắc {}", id, e);
        }
    }
}
