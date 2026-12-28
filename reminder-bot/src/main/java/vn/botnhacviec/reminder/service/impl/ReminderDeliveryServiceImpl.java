package vn.botnhacviec.reminder.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.ChannelRegistry;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.domain.ChannelAccount;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.config.SchedulerProperties;
import vn.botnhacviec.conversation.service.MessageSendingService;
import vn.botnhacviec.conversation.utils.ReplyBuilder;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.reminder.constants.ReminderConstants;
import vn.botnhacviec.reminder.constants.ReminderDeliveryMessages;
import vn.botnhacviec.reminder.domain.DeliveryLog;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderSent;
import vn.botnhacviec.reminder.repository.DeliveryLogRepository;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.ReminderDeliveryService;
import vn.botnhacviec.team.service.TeamNotificationService;
import vn.botnhacviec.team.service.TeamService;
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

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.context.ApplicationEventPublisher events;

    private static final Logger log = LoggerFactory.getLogger(ReminderDeliveryServiceImpl.class);

    private final DebtLedgerService ledger;
    private final PersonalItemService organizer;
    private final ReminderRepository reminders;
    private final AppUserRepository users;
    private final ChannelAccountRepository accounts;
    private final DeliveryLogRepository logs;
    private final ChannelRegistry channels;
    private final TimeProvider time;
    private final SchedulerProperties scheduling;
    private final TransactionTemplate tx;
    private final MessageSendingService sender;
    @org.springframework.beans.factory.annotation.Autowired
    private vn.botnhacviec.planner.repository.PlannerBoardRepository holidays;
    private final TeamService team;
    private final TeamNotificationService notifier;
    private final AccountGuardService guard;

    public ReminderDeliveryServiceImpl(ReminderRepository reminders, AppUserRepository users, ChannelAccountRepository accounts,
                           DeliveryLogRepository logs, ChannelRegistry channels, TimeProvider time,
                           SchedulerProperties scheduling, TransactionTemplate tx, MessageSendingService sender, TeamService team,
                           TeamNotificationService notifier, AccountGuardService guard,
                           DebtLedgerService ledger,PersonalItemService organizer) {
        this.organizer=organizer;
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
        this.team = team;
        this.notifier = notifier;
    }

    private record Snapshot(Reminder reminder, AppUser user, List<ChannelAccount> accounts) {
    }

    private record Attempt(Long accountId, boolean success, String error) {
    }

    @Override
    public void deliver(long reminderId) {
        Snapshot s = tx.execute(st -> {
            Reminder r = reminders.findById(reminderId).orElse(null);
            if (r == null || r.getStatus() != Reminder.Status.SENDING) {
                return null;
            }
            AppUser u = users.findById(r.getUserId()).orElseThrow();
            return new Snapshot(r, u, orderAccounts(r, accounts.findByUserIdOrderByPrimaryDescIdAsc(u.getId())));
        });
        if (s == null) {
            return;
        }
        Reminder r = s.reminder();
        AppUser user = s.user();
        if (guard.suspended(user.getId())) {
            tx.executeWithoutResult(st -> reminders.findById(reminderId).filter(x -> x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x -> x.deferTo(time.now().plusSeconds(ReminderConstants.SUSPENDED_RETRY_SECONDS))));
            return;
        }
        ZoneId zone = user.zone();
        Instant now = time.now();
        LocalDateTime localNow = time.nowIn(zone);

        // Giờ yên lặng → dời tới lúc hết giờ yên lặng
        if (user.isQuiet(localNow.toLocalTime())) {
            Instant until = quietEnd(localNow, user.getQuietTo()).atZone(zone).toInstant();
            tx.executeWithoutResult(st -> reminders.findById(reminderId).ifPresent(x -> {
                if (x.getStatus() == Reminder.Status.SENDING) {
                    x.deferTo(until);
                }
            }));
            log.debug("Nhắc {} rơi vào giờ yên lặng, dời tới {}", reminderId, until);
            return;
        }

        // Nhắc lặp: tính lần kế tiếp (bỏ qua các lần đã lỡ nếu server tắt lâu)
        Instant nextEvent = null;
        Instant nextFire = null;
        Recurrence rule = r.recurrenceRule();
        if (rule != null) {
            LocalDateTime n = rule.afterOccurrence(LocalDateTime.ofInstant(r.getEventAt(),zone));
            if (rule.freq()==Recurrence.Freq.INTERVAL && !n.isAfter(localNow)) {
                n=rule.nextAfter(localNow);
            }
            Instant f;
            while (!(f = fire(n, zone, r.getRemindBeforeMinutes())).isAfter(now)) {
                n = rule.nextAfter(n);
            }
            nextEvent = n.atZone(zone).toInstant();
            nextFire = f;
        }

        var repeat=organizer.repeat(user.getId(),reminderId,r.getEventAt().atZone(zone).toLocalDate());
        if(repeat.birthday()!=null) {
            var md=java.time.MonthDay.from(repeat.birthday());
            int year=localNow.getYear()+1;
            nextEvent=md.atYear(year).atTime(8,0).atZone(zone).toInstant();
            nextFire=nextEvent;
        }
        boolean away = r.getGroupTaskId()==null && r.getDebtId()==null && holidays.skip(user.getId(), r.getFireAt(),
                vn.botnhacviec.language.utils.ChatLanguage.fold(r.getContent()));
        if (away && nextEvent==null) {
            tx.executeWithoutResult(st -> reminders.findById(reminderId).filter(x -> x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x -> x.setStatus(Reminder.Status.CANCELLED)));
            return;
        }
        if((repeat.skip() || away) && nextEvent!=null) {
            final Instant event=nextEvent, scheduled=nextFire;
            tx.executeWithoutResult(st->reminders.findById(reminderId).filter(x->x.getStatus()==Reminder.Status.SENDING)
                    .ifPresent(x->x.advanceRecurring(event,scheduled,now)));
            return;
        }
        OutgoingMessage msg = ReplyBuilder.due(r, zone, localNow.toLocalDate(), nextEvent);
        if(r.getDebtId()!=null) {
            var debt=ledger.all(user.getId()).stream().filter(d->r.getDebtId().equals(d.id()) && d.amount()>0).findFirst();
            if(debt.isEmpty()) {
                tx.executeWithoutResult(st->reminders.findById(reminderId).filter(x->x.getStatus()==Reminder.Status.SENDING)
                        .ifPresent(x->x.setStatus(Reminder.Status.CANCELLED)));
                return;
            }
            String balance=String.format(java.util.Locale.GERMANY,ReminderDeliveryMessages.DELIVER_TEXT,debt.get().amount());
            msg=new OutgoingMessage(ReminderDeliveryMessages.HIEN_CON_NO_DANH_DAU.formatted(msg.text(), debt.get().name(), balance),msg.buttons());
        }
        List<Attempt> attempts = new ArrayList<>();
        boolean sent = false;
        boolean temporary = false;
        for (ChannelAccount acc : s.accounts()) {
            Optional<ChannelAdapter> adapter = channels.get(acc.getChannel());
            if (adapter.isEmpty() || !adapter.get().canSendNow(acc, now)) {
                continue;
            }
            try {
                sender.send(adapter.get(), acc.getExternalChatId(), acc.getId(), guard.chatLocked(acc.getId())
                        ? OutgoingMessage.of(ReminderDeliveryMessages.CO_LOI_NHAC_DEN_GIO) : msg);
                attempts.add(new Attempt(acc.getId(), true, null));
                sent = true;
                break;
            } catch (ChannelException e) {
                attempts.add(new Attempt(acc.getId(), false, e.kind() + ": " + e.getMessage()));
                if (e.kind() == ChannelException.Kind.BLOCKED) {
                    tx.executeWithoutResult(st -> accounts.findById(acc.getId()).ifPresent(a -> a.setBlocked(true)));
                } else if (e.kind() == ChannelException.Kind.TEMPORARY) {
                    temporary = true;
                }
                log.warn("Gửi nhắc {} qua {} lỗi: {}", reminderId, acc.getChannel(), e.getMessage());
            } catch (RuntimeException e) {
                attempts.add(new Attempt(acc.getId(), false, e.toString()));
                temporary = true;
                log.error("Lỗi không mong đợi khi gửi nhắc {}", reminderId, e);
            }
        }
        // Việc nhóm mà người được giao chưa nhắn riêng với bot → nhắc trong nhóm, có gọi tên
        if (!sent && r.getGroupTaskId() != null) {
            OutgoingMessage inGroup = new OutgoingMessage(ReminderDeliveryMessages.OI.formatted(team.nameOf(user.getId()), msg.text()),
                    msg.buttons());
            if (notifier.sendToGroup(r.getWorkspaceId(), inGroup)) {
                attempts.add(new Attempt(null, true, ReminderDeliveryMessages.GUI_TRONG_NHOM));
                sent = true;
            }
        }
        if (attempts.isEmpty()) {
            attempts.add(new Attempt(null, false, ReminderDeliveryMessages.KHONG_CO_KENH_NAO_NHAN));
        }

        final boolean ok = sent;
        final boolean retry = temporary;
        final Instant ne = nextEvent;
        final Instant nf = nextFire;
        tx.executeWithoutResult(st -> {
            for (Attempt a : attempts) {
                logs.save(new DeliveryLog(reminderId, a.accountId(), now, a.success(), a.error()));
            }
            Reminder x = reminders.findById(reminderId).orElseThrow();
            if (x.getStatus() != Reminder.Status.SENDING) {
                return; // người dùng đã hủy/sửa trong lúc đang gửi → giữ thay đổi của họ
            }
            if (ok) {
                attempts.stream().filter(a -> a.success() && a.accountId() != null).findFirst()
                        .ifPresent(a -> events.publishEvent(new ReminderSent(a.accountId(), reminderId)));
                if (ne != null) {
                    x.advanceRecurring(ne, nf, now);
                } else {
                    x.markSent(now);
                }
            } else if (retry) {
                x.markFailed(now.plus(Duration.ofMinutes(1L << Math.min(x.getAttempts(), 5))),
                        scheduling.maxAttempts());
            } else if (ne != null) {
                // Lặp lại nhưng không có kênh nào nhắn được lúc này → bỏ lần này, giữ lịch các lần sau
                x.advanceRecurring(ne, nf, now);
            } else {
                x.markFailed(now, 1);
            }
        });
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
