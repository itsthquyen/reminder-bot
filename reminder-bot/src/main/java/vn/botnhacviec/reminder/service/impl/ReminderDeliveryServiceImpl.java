package vn.botnhacviec.reminder.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.reminder.service.DeliveryPlanService;
import vn.botnhacviec.reminder.service.DeliveryRecordService;
import vn.botnhacviec.reminder.service.DeliverySendingService;
import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.reminder.dto.DueReminder;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.constants.ReminderDeliveryMessages;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ReminderDeliveryServiceImpl implements ReminderDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(ReminderDeliveryServiceImpl.class);

    private final DebtLedgerService ledger;
    private final ReminderRepository reminders;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final TimeProvider time;
    private final TransactionTemplate tx;
    private final AccountGuardService guard;
    private final DeliverySendingService sending;
    private final DeliveryRecordService records;
    private final DeliveryPlanService plans;

    public ReminderDeliveryServiceImpl(ReminderRepository reminders, AppUserRepository users, ChannelAccountRepository accounts,
                           TimeProvider time,
                           TransactionTemplate tx, AccountGuardService guard,
                           DebtLedgerService ledger, DeliverySendingService sending, DeliveryRecordService records, DeliveryPlanService plans) {
        this.plans = plans;
        this.records = records;
        this.sending = sending;
        this.ledger=ledger;
        this.guard=guard;
        this.reminders = reminders;
        this.users = users;
        this.accounts = accounts;
        this.time = time;
        this.tx = tx;
    }

    @Override
    public void deliver(long reminderId) {
        Decision.firstOf(new Delivery(reminderId), true,
                this::load, this::respectQuietHours, plans::planNext, plans::skipIfAway, this::compose, sending::send, records::record);
    }

    /** Lấy lời nhắc và người nhận; tài khoản đang khóa thì hoãn. */
    private Decision<Boolean> load(Delivery job) {
        job.s = tx.execute(st -> {
            Reminder r = reminders.findById(job.reminderId).orElse(null);
            if (r == null || r.getStatus() != Reminder.Status.SENDING) {
                return null;
            }
            AppUser u = users.findById(r.getUserId()).orElseThrow();
            return new DueReminder(r, u, orderAccounts(r, accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())));
        });
        if (job.s == null) {
            return Decision.of(true);
        }
        job.r = job.s.reminder();
        job.user = job.s.user();
        if (guard.suspended(job.user.getId())) {
            tx.executeWithoutResult(st -> reminders.findById(job.reminderId).filter(x -> x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x -> x.deferTo(time.now().plusSeconds(ReminderConstants.SUSPENDED_RETRY_SECONDS))));
            return Decision.of(true);
        }
        return Decision.next();
    }

    /** Giờ yên lặng thì dời tới lúc hết giờ. */
    private Decision<Boolean> respectQuietHours(Delivery job) {
        job.zone = job.user.zone();
        job.now = time.now();
        job.localNow = time.nowIn(job.zone);

        // Giờ yên lặng → dời tới lúc hết giờ yên lặng
        if (job.user.isQuiet(job.localNow.toLocalTime())) {
            Instant until = quietEnd(job.localNow, job.user.getQuietTo()).atZone(job.zone).toInstant();
            tx.executeWithoutResult(st -> reminders.findById(job.reminderId).ifPresent(x -> {
                if (x.getStatus() == Reminder.Status.SENDING) {
                    x.deferTo(until);
                }
            }));
            log.debug("Nhắc {} rơi vào giờ yên lặng, dời tới {}", job.reminderId, until);
            return Decision.of(true);
        }

        // Nhắc lặp: tính lần kế tiếp (bỏ qua các lần đã lỡ nếu server tắt lâu)
        return Decision.next();
    }

    /** Viết tin nhắc; khoản nợ đã trả hết thì hủy lời nhắc. */
    private Decision<Boolean> compose(Delivery job) {
        job.msg = ReminderReplies.due(job.r, job.zone, job.localNow.toLocalDate(), job.nextEvent);
        if(job.r.getDebtId()!=null) {
            var debt=ledger.all(job.user.getId()).stream().filter(d->job.r.getDebtId().equals(d.id()) && d.amount()>0).findFirst();
            if(debt.isEmpty()) {
                tx.executeWithoutResult(st->reminders.findById(job.reminderId).filter(x->x.getStatus()==Reminder.Status.SENDING)
                        .ifPresent(x->x.setStatus(Reminder.Status.CANCELLED)));
                return Decision.of(true);
            }
            String balance=String.format(java.util.Locale.GERMANY,ReminderDeliveryMessages.AMOUNT_IN_DONG,debt.get().amount());
            job.msg=new OutgoingMessage(ReminderDeliveryMessages.HIEN_CON_NO_DANH_DAU.formatted(job.msg.text(), debt.get().name(), balance),job.msg.buttons());
        }
        return Decision.next();
    }

    /** Kênh nhắc chính của nhắc đứng đầu, sau đó tới các kênh khác (kênh chính của người dùng trước). */
    private static List<ChannelAccount> orderAccounts(Reminder r, List<ChannelAccount> list) {
        List<ChannelAccount> out = new ArrayList<>(list);
        out.sort(Comparator.comparing((ChannelAccount a) -> !a.getId().equals(r.getTargetAccountId())));
        return out;
    }

    /** Thời điểm kết thúc giờ yên lặng kế tiếp (có thể là sáng hôm sau). */
    public static LocalDateTime quietEnd(LocalDateTime now, LocalTime quietTo) {
        LocalDateTime end = now.toLocalDate().atTime(quietTo);
        return end.isAfter(now) ? end : end.plusDays(1);
    }
}
