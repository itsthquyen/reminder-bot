package vn.botnhacviec.healthmetric.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.healthmetric.constants.HealthMessages;
import vn.botnhacviec.healthmetric.constants.HealthMetricKind;
import vn.botnhacviec.healthmetric.domain.HealthMetric;
import vn.botnhacviec.healthmetric.domain.HealthSetting;
import vn.botnhacviec.healthmetric.repository.HealthMetricRepository;
import vn.botnhacviec.healthmetric.repository.HealthSettingRepository;
import vn.botnhacviec.healthmetric.service.HealthMetricService;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class HealthMetricServiceImpl implements HealthMetricService {

    private static final int WATER_FROM_HOUR = 8;
    private static final int WATER_UNTIL_HOUR = 21;

    private final HealthMetricRepository metrics;
    private final HealthSettingRepository settings;
    private final ReminderService reminders;
    private final TimeProvider time;

    public HealthMetricServiceImpl(HealthMetricRepository metrics, HealthSettingRepository settings, ReminderService reminders, TimeProvider time) {
        this.metrics = metrics;
        this.settings = settings;
        this.reminders = reminders;
        this.time = time;
    }

    @Override
    public HealthMetric add(long userId, HealthMetricKind kind, String value, String person, long measuredAt) {
        return metrics.save(new HealthMetric(userId, kind, value, person, measuredAt));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HealthMetric> find(long userId, long id) {
        return metrics.findById(id).filter(m -> m.getUserId() == userId);
    }

    @Override
    public HealthMetric change(HealthMetric metric, Consumer<HealthMetric> change) {
        change.accept(metric);
        return metrics.save(metric);
    }

    @Override
    public void remove(HealthMetric metric) {
        metrics.delete(metric);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HealthMetric> between(long userId, HealthMetricKind kind, String person, long from, long until) {
        return metrics.findByUserIdOrderByMeasuredAtAscIdAsc(userId).stream().filter(m -> kind == null || m.getKind() == kind)
                .filter(m -> m.getMeasuredAt() >= from && m.getMeasuredAt() < until)
                .filter(m -> person == null ? m.getPerson() == null : m.getPerson() != null
                        && ChatLanguage.fold(m.getPerson()).equals(ChatLanguage.fold(person))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HealthSetting setting(long userId) {
        return settings.findById(userId).orElseGet(() -> new HealthSetting(userId));
    }

    @Override
    public HealthSetting changeSetting(long userId, Consumer<HealthSetting> change) {
        var setting = setting(userId);
        change.accept(setting);
        return settings.save(setting);
    }

    @Override
    public boolean remindWater(UserContext context, int everyHours) {
        stopWaterReminder(context);
        var times = new ArrayList<LocalTime>();
        for (int h = WATER_FROM_HOUR; h <= WATER_UNTIL_HOUR; h += everyHours) times.add(LocalTime.of(h, 0));
        var rule = Recurrence.dailyAt(times);
        var outcome = reminders.create(context, new ParseResult(rule.nextAfter(time.nowIn(context.user().zone())), rule, null,
                HealthMessages.REMIND_TEXT, false, null), HealthMessages.REMIND_TEXT);
        if (!(outcome instanceof ReminderService.CreateOutcome.Created created)) return false;
        changeSetting(context.user().getId(), s -> s.setWaterReminderId(created.reminder().getId()));
        return true;
    }

    @Override
    public void stopWaterReminder(UserContext context) {
        Long old = setting(context.user().getId()).getWaterReminderId();
        if (old == null) return;
        reminders.act(context.user(), old, ReminderService.Action.CANCEL);
        changeSetting(context.user().getId(), s -> s.setWaterReminderId(null));
    }
}
