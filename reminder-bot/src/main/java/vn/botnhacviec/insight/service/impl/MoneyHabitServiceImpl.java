package vn.botnhacviec.insight.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.EntrySavedListener;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.insight.constants.InsightCodes;
import vn.botnhacviec.insight.constants.InsightConstants;
import vn.botnhacviec.insight.dto.MoneyHabit;
import vn.botnhacviec.insight.dto.Period;
import vn.botnhacviec.insight.repository.MoneyHabitRepository;
import vn.botnhacviec.insight.service.MoneyAlertService;
import vn.botnhacviec.insight.service.MoneyHabitService;
import vn.botnhacviec.insight.service.SpendingInsightService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.insight.constants.MoneyHabitConstants.*;
import static vn.botnhacviec.insight.constants.MoneyHabitMessages.*;
import static vn.botnhacviec.insight.utils.WeeklyButtons.button;

@Service
public class MoneyHabitServiceImpl implements MoneyHabitService, EntrySavedListener {

    private final MoneyHabitRepository habits;
    private final MoneyAlertService alerts;
    private final SpendingInsightService insights;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public MoneyHabitServiceImpl(MoneyHabitRepository habits, MoneyAlertService alerts, SpendingInsightService insights,
            UserNotificationService notifications, AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.habits = habits;
        this.alerts = alerts;
        this.insights = insights;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    @Override
    @Transactional
    public Optional<FeatureResult> say(FeatureMessage message) {
        if (OFF.matcher(message.folded()).matches()) return Optional.of(turnOff(message.userId()));
        if (!ON.matcher(message.folded()).matches()) return Optional.empty();
        return Optional.of(turnOn(message.userId(), clock(message.folded())));
    }

    @Override
    @Transactional
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        long uid = message.userId();
        LocalDate today = message.today();
        return Optional.ofNullable(switch (data) {
            case BOTH -> {
                weeklyOn(uid);
                yield turnOn(uid, EVENING_AT);
            }
            case EVENING -> turnOn(uid, EVENING_AT);
            case WEEKLY -> FeatureResult.of(InsightCodes.WEEKLY_REPORT_ON).say(weeklyOn(uid));
            case DECLINE -> FeatureResult.of(InsightCodes.ACK).say(DECLINED);
            case STOP -> turnOff(uid);
            case NOTHING_TODAY -> {
                habits.find(uid).ifPresent(h -> habits.saveIgnored(uid, 0, h.on()));
                yield FeatureResult.of(InsightCodes.ACK).say(NOTHING_NOTED);
            }
            case COMPARE_MONTH -> FeatureResult.of(InsightCodes.REPORT_CATEGORY)
                    .say(insights.compare(uid, null, Period.monthToDate(today, 1), List.of()));
            case LARGEST -> FeatureResult.of(InsightCodes.REPORT_LARGEST)
                    .say(insights.describeLargest(uid, null, today.withDayOfMonth(1), today));
            default -> null;
        });
    }

    private FeatureResult turnOn(long uid, LocalTime at) {
        habits.save(uid, true, at);
        return FeatureResult.of(InsightCodes.EVENING_LOG_ON).say(EVENING_ON.formatted(VnFormat.time(at)));
    }

    private FeatureResult turnOff(long uid) {
        habits.save(uid, false, habits.find(uid).map(MoneyHabit::at).orElse(EVENING_AT));
        return FeatureResult.of(InsightCodes.EVENING_LOG_OFF).say(EVENING_OFF);
    }

    private String weeklyOn(long uid) {
        var setting = alerts.change(uid, s -> {
            if (s.getWeeklyDay() == null) s.setWeeklyDay(InsightConstants.WEEKLY_DAY.getValue());
        });
        return MoneyReportHandlerImpl.describe(setting);
    }

    /** “21h”, “9h tối” là 21 giờ; không nói giờ thì dùng giờ mặc định. */
    private static LocalTime clock(String said) {
        var match = CLOCK.matcher(said);
        if (!match.find()) return EVENING_AT;
        int hour = Integer.parseInt(match.group(1));
        int minute = match.group(2) == null ? 0 : Integer.parseInt(match.group(2));
        if (hour < NOON) hour += NOON;
        return hour > LAST_HOUR || minute > LAST_MINUTE ? EVENING_AT : LocalTime.of(hour, minute);
    }

    /** Lời mời sau tuần ghi sổ đầu tiên. Chỉ có đúng một lần. */
    @Override
    @Transactional
    public Optional<OutgoingMessage> afterSaved(AppUser user) {
        long uid = user.getId();
        var habit = habits.find(uid);
        if (habit.isPresent() && (habit.get().on() || habit.get().invitedOn() != null)) return Optional.empty();
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        if (habits.countDays(uid, today.minusDays(INVITE_LOOK_BACK_DAYS)) < DAYS_BEFORE_INVITE) return Optional.empty();
        habits.saveInvited(uid, EVENING_AT, today);
        return Optional.of(new OutgoingMessage(INVITE, List.of(List.of(button(BOTH_BUTTON, BOTH)),
                List.of(button(EVENING_BUTTON, EVENING), button(WEEKLY_BUTTON, WEEKLY)), List.of(button(NO_BUTTON, DECLINE)))));
    }

    @Override
    public int sendEvening() {
        int sent = 0;
        for (var habit : habits.findOn()) {
            var user = users.findById(habit.userId());
            if (user.isEmpty()) continue;
            LocalDateTime now = time.nowIn(user.get().zone());
            LocalDateTime due = now.toLocalDate().atTime(habit.at());
            if (now.isBefore(due) || now.isAfter(due.plusMinutes(WINDOW_MINUTES))) continue;
            if (remind(habit, now.toLocalDate())) sent++;
        }
        return sent;
    }

    /** Giành quyền trước khi gửi, để khởi động lại hay chạy hai tiến trình cũng không nhắc hai lần. */
    private boolean remind(MoneyHabit habit, LocalDate today) {
        long uid = habit.userId();
        Integer ignored = transactions.execute(tx -> {
            if (!habits.claim(uid, today)) return null;
            LocalDate since = habit.lastOn() == null ? today : habit.lastOn();
            int before = habits.countDays(uid, since) > 0 ? 0 : habit.ignored();
            if (habits.countDays(uid, today) > 0) {
                habits.saveIgnored(uid, 0, true);
                return null;
            }
            habits.saveIgnored(uid, before + 1, before + 1 < MAX_IGNORED);
            return before + 1;
        });
        if (ignored == null) return false;
        boolean last = ignored >= MAX_IGNORED;
        return notifications.send(uid, new OutgoingMessage(last ? EVENING_REMINDER + EVENING_LAST : EVENING_REMINDER, last ? List.of()
                : List.of(List.of(button(NOTHING_BUTTON, NOTHING_TODAY), button(STOP_BUTTON, STOP)))));
    }
}
