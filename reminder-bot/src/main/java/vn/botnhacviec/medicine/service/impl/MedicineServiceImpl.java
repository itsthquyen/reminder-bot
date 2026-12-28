package vn.botnhacviec.medicine.service.impl;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.medicine.constants.DoseStatus;
import vn.botnhacviec.medicine.constants.MedicineConstants;
import vn.botnhacviec.medicine.constants.MedicineMessages;
import vn.botnhacviec.medicine.domain.DoseLog;
import vn.botnhacviec.medicine.domain.Medicine;
import vn.botnhacviec.medicine.repository.DoseLogRepository;
import vn.botnhacviec.medicine.repository.MedicineRepository;
import vn.botnhacviec.medicine.service.MedicineService;
import vn.botnhacviec.medicine.utils.MedicineView;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.dto.ReminderAnswered;
import vn.botnhacviec.reminder.dto.ReminderSent;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class MedicineServiceImpl implements MedicineService {

    private static final int MINUTES_PER_DAY = 24 * 60;

    private final MedicineRepository medicines;
    private final DoseLogRepository doses;
    private final ReminderService reminders;
    private final FeatureContextService contexts;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;

    public MedicineServiceImpl(MedicineRepository medicines, DoseLogRepository doses, ReminderService reminders, FeatureContextService contexts,
                               UserNotificationService notifications, AppUserRepository users, TimeProvider time) {
        this.medicines = medicines;
        this.doses = doses;
        this.reminders = reminders;
        this.contexts = contexts;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
    }

    // ------------------------------------------------------------------ khai báo

    @Override
    public Optional<Medicine> add(UserContext context, String name, List<LocalTime> times) {
        long userId = context.user().getId();
        if (active(userId).size() >= MedicineConstants.MAX_MEDICINES) return Optional.empty();
        var medicine = medicines.save(new Medicine(userId, name));
        var rule = Recurrence.dailyAt(times);
        var parsed = new ParseResult(rule.nextAfter(time.nowIn(context.user().zone())), rule, null, MedicineView.reminder(medicine), false, null);
        if (!(reminders.create(context, parsed, name) instanceof ReminderService.CreateOutcome.Created created)) {
            medicines.delete(medicine);
            return Optional.empty();
        }
        medicine.setReminderId(created.reminder().getId());
        return Optional.of(medicine);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Medicine> active(long userId) {
        return medicines.findByUserIdAndActiveTrueOrderById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Medicine> find(long userId, long id) {
        return medicines.findByIdAndUserId(id, userId).filter(Medicine::isActive);
    }

    @Override
    public Medicine change(UserContext context, Medicine medicine, Consumer<Medicine> change) {
        change.accept(medicine);
        reminders.change(context.user(), medicine.getReminderId(), null, null, false, null, MedicineView.reminder(medicine));
        return medicines.save(medicine);
    }

    private Optional<Recurrence> rule(Medicine medicine) {
        return reminders.any(medicine.getUserId(), medicine.getReminderId()).map(Reminder::recurrenceRule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocalTime> times(Medicine medicine) {
        return rule(medicine).map(r -> r.slots().isEmpty() ? List.of(r.time()) : r.slots()).orElse(List.of());
    }

    @Override
    public void setTimes(UserContext context, Medicine medicine, List<LocalTime> times) {
        if (medicine.getEveryDays() > 1) {
            setRule(context, medicine, everyDays(context, times.getFirst(), medicine.getEveryDays()));
            return;
        }
        setRule(context, medicine, Recurrence.dailyAt(times));
    }

    @Override
    public void setEveryDays(UserContext context, Medicine medicine, int days) {
        setRule(context, medicine, everyDays(context, times(medicine).getFirst(), days));
        medicine.setEveryDays(days);
        medicines.save(medicine);
    }

    private Recurrence everyDays(UserContext context, LocalTime at, int days) {
        return Recurrence.interval(Recurrence.daily(at).nextAfter(time.nowIn(context.user().zone())), days * MINUTES_PER_DAY);
    }

    private void setRule(UserContext context, Medicine medicine, Recurrence rule) {
        reminders.change(context.user(), medicine.getReminderId(), rule.nextAfter(time.nowIn(context.user().zone())), rule, true, null, null);
    }

    @Override
    public void stop(UserContext context, Medicine medicine) {
        reminders.act(context.user(), medicine.getReminderId(), ReminderService.Action.CANCEL);
        medicine.setActive(false);
        medicines.save(medicine);
    }

    // ------------------------------------------------------------------ liều uống

    /** Vừa nhắc uống: ghi một liều đang chờ trả lời. */
    @EventListener
    public void onSent(ReminderSent sent) {
        medicines.findByReminderIdAndActiveTrue(sent.reminderId()).ifPresent(medicine -> {
            long now = time.now().getEpochSecond();
            if (doses.findByMedicineIdAndDueAt(medicine.getId(), now).isEmpty()) doses.save(new DoseLog(medicine.getId(), now, DoseStatus.DUE));
            contexts.open(sent.accountId(), FeatureKind.MEDICINE, MedicineConstants.DUE_STEP, medicine.getId().toString());
        });
    }

    /** Bấm nút “Xong” dưới lời nhắc cũng là đã uống. */
    @EventListener
    public void onAnswered(ReminderAnswered answered) {
        if (!answered.done()) return;
        medicines.findByReminderIdAndActiveTrue(answered.reminderId()).ifPresent(medicine -> waitingDose(medicine).ifPresent(dose -> take(medicine, dose)));
    }

    private Optional<DoseLog> waitingDose(Medicine medicine) {
        return doses.findFirstByMedicineIdAndStatusAndDueAtGreaterThanEqualOrderByDueAtDesc(medicine.getId(), DoseStatus.DUE, since());
    }

    private long since() {
        return time.now().getEpochSecond() - MedicineConstants.ANSWER_HOURS * TimeUnits.SECONDS_PER_HOUR;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Medicine> waiting(long userId) {
        return active(userId).stream().filter(m -> waitingDose(m).isPresent()).findFirst();
    }

    @Override
    public boolean record(UserContext context, Medicine medicine, DoseStatus status) {
        var dose = waitingDose(medicine);
        if (dose.isEmpty()) {
            var last = doses.findFirstByMedicineIdAndStatusAndDueAtGreaterThanEqualOrderByDueAtDesc(medicine.getId(), DoseStatus.TAKEN, since());
            if (last.isPresent() && status == DoseStatus.TAKEN) return false;
            dose = Optional.of(new DoseLog(medicine.getId(), time.now().getEpochSecond(), DoseStatus.DUE));
        }
        if (status == DoseStatus.TAKEN) take(medicine, dose.get());
        else {
            dose.get().record(status, time.now().getEpochSecond());
            doses.save(dose.get());
        }
        reminders.act(context.user(), medicine.getReminderId(), ReminderService.Action.DONE);
        return true;
    }

    private void take(Medicine medicine, DoseLog dose) {
        dose.record(DoseStatus.TAKEN, time.now().getEpochSecond());
        doses.save(dose);
        if (medicine.getStock() == null) return;
        medicine.setStock(medicine.getStock().subtract(medicine.getDose()).max(BigDecimal.ZERO));
        medicines.save(medicine);
    }

    @Override
    public boolean undoTaken(UserContext context, Medicine medicine) {
        var last = doses.findFirstByMedicineIdAndStatusAndDueAtGreaterThanEqualOrderByDueAtDesc(medicine.getId(), DoseStatus.TAKEN, since());
        if (last.isEmpty()) return false;
        last.get().record(DoseStatus.DUE, time.now().getEpochSecond());
        doses.save(last.get());
        if (medicine.getStock() != null) medicine.setStock(medicine.getStock().add(medicine.getDose()));
        medicines.save(medicine);
        return true;
    }

    @Override
    public void missed(UserContext context, Medicine medicine, LocalTime at) {
        LocalDate today = time.nowIn(context.user().zone()).toLocalDate();
        long from = today.atTime(at).minusHours(1).atZone(context.user().zone()).toEpochSecond();
        var dose = doses.findByMedicineIdInAndDueAtBetweenOrderByDueAt(List.of(medicine.getId()), from, from
                + 2 * TimeUnits.SECONDS_PER_HOUR).stream().findFirst()
                .orElseGet(() -> new DoseLog(medicine.getId(), from + TimeUnits.SECONDS_PER_HOUR, DoseStatus.DUE));
        dose.record(DoseStatus.MISSED, time.now().getEpochSecond());
        doses.save(dose);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoseLog> doses(UserContext context, LocalDate from, LocalDate until) {
        var ids = active(context.user().getId()).stream().map(Medicine::getId).toList();
        if (ids.isEmpty()) return List.of();
        return doses.findByMedicineIdInAndDueAtBetweenOrderByDueAt(ids, from.atStartOfDay(context.user().zone()).toEpochSecond(),
                until.atStartOfDay(context.user().zone()).toEpochSecond() - 1);
    }

    @Override
    public void clearDoses(long userId) {
        doses.deleteByMedicineIdIn(active(userId).stream().map(Medicine::getId).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Integer> daysLeft(Medicine medicine) {
        int perDay = Math.max(1, times(medicine).size());
        if (medicine.getStock() == null || medicine.getDose().signum() <= 0) return Optional.empty();
        return Optional.of(medicine.getStock().multiply(BigDecimal.valueOf(medicine.getEveryDays()))
                .divide(medicine.getDose().multiply(BigDecimal.valueOf(perDay)), 0, RoundingMode.DOWN).intValue());
    }

    @Override
    public int finishDue() {
        int finished = 0;
        LocalDate earliest = LocalDate.ofInstant(time.now(), ZoneOffset.MAX);
        for (var medicine : medicines.findByActiveTrueAndEndOnBefore(earliest)) {
            var user = users.findById(medicine.getUserId());
            LocalDateTime now = user.map(u -> time.nowIn(u.zone())).orElse(null);
            if (now != null && !medicine.getEndOn().isBefore(now.toLocalDate())) continue;
            medicine.setActive(false);
            medicines.save(medicine);
            user.ifPresent(u -> {
                reminders.act(u, medicine.getReminderId(), ReminderService.Action.CANCEL);
                notifications.send(u.getId(), OutgoingMessage.of(MedicineMessages.FINISHED.formatted(MedicineView.name(medicine))));
            });
            finished++;
        }
        return finished;
    }
}
