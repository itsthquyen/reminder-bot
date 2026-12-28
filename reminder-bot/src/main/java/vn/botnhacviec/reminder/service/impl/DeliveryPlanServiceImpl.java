package vn.botnhacviec.reminder.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.reminder.service.DeliveryPlanService;
import vn.botnhacviec.reminder.dto.Delivery;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.reminder.service.ReminderPause;
import vn.botnhacviec.reminder.service.RepeatPolicy;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class DeliveryPlanServiceImpl implements DeliveryPlanService {

    private final RepeatPolicy repeats;
    private final ReminderRepository reminders;
    private final TransactionTemplate tx;
    private final ReminderPause holidays;

    public DeliveryPlanServiceImpl(RepeatPolicy repeats, ReminderRepository reminders, TransactionTemplate tx,
            ReminderPause holidays) {
        this.repeats = repeats;
        this.reminders = reminders;
        this.tx = tx;
        this.holidays = holidays;
    }

    @Override
    public Decision<Boolean> planNext(Delivery job) {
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

    @Override
    public Decision<Boolean> skipIfAway(Delivery job) {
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

    private static Instant fire(LocalDateTime event, ZoneId zone, Integer beforeMinutes) {
        Instant e = event.atZone(zone).toInstant();
        return beforeMinutes == null ? e : e.minus(Duration.ofMinutes(beforeMinutes));
    }
}
