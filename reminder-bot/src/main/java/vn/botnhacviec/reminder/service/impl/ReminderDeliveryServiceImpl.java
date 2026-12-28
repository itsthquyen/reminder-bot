package vn.botnhacviec.reminder.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.reminder.dto.RepeatDecision;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.SchedulerProperties;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messaging.service.MessageSendingService;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.constants.ReminderDeliveryMessages;
import vn.botnhacviec.reminder.domain.DeliveryLog;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderSent;
import vn.botnhacviec.reminder.repository.DeliveryLogRepository;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.GroupReminderSender;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;
import vn.botnhacviec.reminder.service.ReminderPause;
import vn.botnhacviec.reminder.service.RepeatPolicy;
import vn.botnhacviec.reminder.utils.ReminderReplies;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class ReminderDeliveryServiceImpl implements ReminderDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(ReminderDeliveryServiceImpl.class);

    private final DebtLedgerService ledger;
    private final RepeatPolicy repeats;
    private final ReminderRepository reminders;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final DeliveryLogRepository logs;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final SchedulerProperties scheduling;
    private final TransactionTemplate tx;
    private final MessageSendingService sender;
    private final ReminderPause holidays;
    private final ApplicationEventPublisher events;
    private final GroupReminderSender group;
    private final AccountGuardService guard;

    public ReminderDeliveryServiceImpl(ReminderRepository reminders, AppUserRepository users, ChannelAccountRepository accounts,
                           DeliveryLogRepository logs, ChannelRegistry channels, TimeProvider time,
                           SchedulerProperties scheduling, TransactionTemplate tx, MessageSendingService sender, GroupReminderSender group,
                           AccountGuardService guard,
                           DebtLedgerService ledger, RepeatPolicy repeats, ReminderPause holidays, ApplicationEventPublisher events) {
        this.repeats = repeats;
        this.holidays = holidays;
        this.events = events;
        this.ledger=ledger;
        this.guard=guard;
        this.reminders = reminders;
        this.users = users;
        this.accounts = accounts;
        this.logs = logs;
        this.channels = channels;
        this.time = time;
        this.scheduling = scheduling;
        this.tx = tx;
        this.sender = sender;
        this.group = group;
    }

    private record Snapshot(Reminder reminder, AppUser user, List<ChannelAccount> accounts) {
    }

    private record Attempt(Long accountId, boolean success, String error) {
    }

    @Override
    public void deliver(long reminderId) {
        Decision.firstOf(new Delivery(reminderId), true,
                this::load, this::respectQuietHours, this::planNext, this::skipIfAway, this::compose, this::send, this::record);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class Delivery {
        private final long reminderId;
        private Snapshot s;
        private Reminder r;
        private AppUser user;
        private ZoneId zone;
        private Instant now;
        private LocalDateTime localNow;
        private Instant nextEvent;
        private Instant nextFire;
        private RepeatDecision repeat;
        private OutgoingMessage msg;
        private List<Attempt> attempts;
        private boolean sent;
        private boolean temporary;

        private Delivery(long reminderId) {
            this.reminderId = reminderId;
        }
    }

    /** Lấy lời nhắc và người nhận; tài khoản đang khóa thì hoãn. */
    private Decision<Boolean> load(Delivery job) {
        job.s = tx.execute(st -> {
            Reminder r = reminders.findById(job.reminderId).orElse(null);
            if (r == null || r.getStatus() != Reminder.Status.SENDING) {
                return null;
            }
            AppUser u = users.findById(r.getUserId()).orElseThrow();
            return new Snapshot(r, u, orderAccounts(r, accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())));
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

    /** Nhắc lặp: tính lần kế tiếp, bỏ các lần đã lỡ nếu máy chủ tắt lâu. */
    private Decision<Boolean> planNext(Delivery job) {
        job.nextEvent = null;
        job.nextFire = null;
        Recurrence rule = job.r.recurrenceRule();
        if (rule != null) {
            LocalDateTime n = rule.afterOccurrence(LocalDateTime.ofInstant(job.r.getEventAt(),job.zone));
            if (rule.freq()==Recurrence.Freq.INTERVAL && !n.isAfter(job.localNow)) {
                n=rule.nextAfter(job.localNow);
            }
            Instant f;
            while (!(f = fire(n, job.zone, job.r.getRemindBeforeMinutes())).isAfter(job.now)) {
                n = rule.nextAfter(n);
            }
            job.nextEvent = n.atZone(job.zone).toInstant();
            job.nextFire = f;
        }

        job.repeat=repeats.repeat(job.user.getId(),job.reminderId,job.r.getEventAt().atZone(job.zone).toLocalDate());
        if(job.repeat.birthday()!=null) {
            var md=java.time.MonthDay.from(job.repeat.birthday());
            int year=job.localNow.getYear()+1;
            job.nextEvent=md.atYear(year).atTime(8,0).atZone(job.zone).toInstant();
            job.nextFire=job.nextEvent;
        }
        return Decision.next();
    }

    /** Đang nghỉ phép, hoặc lần này được bỏ qua. */
    private Decision<Boolean> skipIfAway(Delivery job) {
        boolean away = job.r.getGroupTaskId()==null && job.r.getDebtId()==null && holidays.skip(job.user.getId(), job.r.getFireAt(),
                ChatLanguage.fold(job.r.getContent()));
        if (away && job.nextEvent==null) {
            tx.executeWithoutResult(st -> reminders.findById(job.reminderId).filter(x -> x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x -> x.setStatus(Reminder.Status.CANCELLED)));
            return Decision.of(true);
        }
        if((job.repeat.skip() || away) && job.nextEvent!=null) {
            final Instant event=job.nextEvent, scheduled=job.nextFire;
            tx.executeWithoutResult(st->reminders.findById(job.reminderId).filter(x->x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x->x.advanceRecurring(event,scheduled,job.now)));
            return Decision.of(true);
        }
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
            String balance=String.format(java.util.Locale.GERMANY,ReminderDeliveryMessages.DELIVER_TEXT,debt.get().amount());
            job.msg=new OutgoingMessage(ReminderDeliveryMessages.HIEN_CON_NO_DANH_DAU.formatted(job.msg.text(), debt.get().name(), balance),job.msg.buttons());
        }
        return Decision.next();
    }

    /** Gửi lần lượt qua từng kênh. */
    private Decision<Boolean> send(Delivery job) {
        job.attempts = new ArrayList<>();
        job.sent = false;
        job.temporary = false;
        for (ChannelAccount acc : job.s.accounts()) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isEmpty() || !adapter.get().canSendNow(acc, job.now)) {
                continue;
            }
            try {
                sender.send(adapter.get(), acc.getExternalChatId(), acc.getId(), guard.chatLocked(acc.getId())
                        ? OutgoingMessage.of(ReminderDeliveryMessages.CO_LOI_NHAC_DEN_GIO) : job.msg);
                job.attempts.add(new Attempt(acc.getId(), true, null));
                job.sent = true;
                break;
            } catch (ChannelException e) {
                job.attempts.add(new Attempt(acc.getId(), false, e.kind() + ": " + e.getMessage()));
                if (e.kind() == ChannelException.Kind.BLOCKED) {
                    tx.executeWithoutResult(st -> accounts.findById(acc.getId()).ifPresent(a -> a.setBlocked(true)));
                } else if (e.kind() == ChannelException.Kind.TEMPORARY) {
                    job.temporary = true;
                }
                log.warn("Gửi nhắc {} qua {} lỗi: {}", job.reminderId, acc.getChannel(), e.getMessage());
            } catch (RuntimeException e) {
                job.attempts.add(new Attempt(acc.getId(), false, e.toString()));
                job.temporary = true;
                log.error("Lỗi không mong đợi khi gửi nhắc {}", job.reminderId, e);
            }
        }
        // Việc nhóm mà người được giao chưa nhắn riêng với bot → nhắc trong nhóm, có gọi tên
        if (!job.sent && job.r.getGroupTaskId() != null) {
            OutgoingMessage inGroup = new OutgoingMessage(ReminderDeliveryMessages.OI.formatted(group.nameOf(job.user.getId()), job.msg.text()),
                    job.msg.buttons());
            if (group.sendToGroup(job.r.getWorkspaceId(), inGroup)) {
                job.attempts.add(new Attempt(null, true, ReminderDeliveryMessages.GUI_TRONG_NHOM));
                job.sent = true;
            }
        }
        if (job.attempts.isEmpty()) {
            job.attempts.add(new Attempt(null, false, ReminderDeliveryMessages.KHONG_CO_KENH_NAO_NHAN));
        }
        return Decision.next();
    }

    /** Ghi kết quả và đặt lần kế tiếp. */
    private Decision<Boolean> record(Delivery job) {
        final boolean ok = job.sent;
        final boolean retry = job.temporary;
        final Instant ne = job.nextEvent;
        final Instant nf = job.nextFire;
        tx.executeWithoutResult(st -> {
            for (Attempt a : job.attempts) {
                logs.save(new DeliveryLog(job.reminderId, a.accountId(), job.now, a.success(), a.error()));
            }
            Reminder x = reminders.findById(job.reminderId).orElseThrow();
            if (x.getStatus() != Reminder.Status.SENDING) {
                return; // người dùng đã hủy/sửa trong lúc đang gửi → giữ thay đổi của họ
            }
            if (ok) {
                job.attempts.stream().filter(a -> a.success() && a.accountId() != null).findFirst()
                        .ifPresent(a -> events.publishEvent(new ReminderSent(a.accountId(), job.reminderId)));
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

    /** Kênh nhắc chính của nhắc đứng đầu, sau đó tới các kênh khác (kênh chính của người dùng trước). */
    private static List<ChannelAccount> orderAccounts(Reminder r, List<ChannelAccount> list) {
        List<ChannelAccount> out = new ArrayList<>(list);
        out.sort(Comparator.comparing((ChannelAccount a) -> !a.getId().equals(r.getTargetAccountId())));
        return out;
    }

    private static Instant fire(LocalDateTime event, ZoneId zone, Integer beforeMinutes) {
        Instant e = event.atZone(zone).toInstant();
        return beforeMinutes == null ? e : e.minus(Duration.ofMinutes(beforeMinutes));
    }

    /** Thời điểm kết thúc giờ yên lặng kế tiếp (có thể là sáng hôm sau). */
    public static LocalDateTime quietEnd(LocalDateTime now, LocalTime quietTo) {
        LocalDateTime end = now.toLocalDate().atTime(quietTo);
        return end.isAfter(now) ? end : end.plusDays(1);
    }
}
