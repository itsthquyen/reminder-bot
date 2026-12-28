package vn.botnhacviec.pomodoro.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.pomodoro.constants.PomodoroCodes;
import vn.botnhacviec.pomodoro.constants.PomodoroConstants;
import vn.botnhacviec.pomodoro.constants.PomodoroMessages;
import vn.botnhacviec.pomodoro.constants.PomodoroWords;
import vn.botnhacviec.pomodoro.constants.SessionStatus;
import vn.botnhacviec.pomodoro.domain.FocusRound;
import vn.botnhacviec.pomodoro.domain.FocusSession;
import vn.botnhacviec.pomodoro.service.PomodoroService;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.pomodoro.constants.PomodoroPatterns.*;

/** “Tập trung 25 phút viết báo cáo”, “tạm dừng”, “hôm nay tập trung được bao lâu”. */
@Service
public class PomodoroHandlerImpl implements FeatureHandler {

    private final PomodoroService pomodoro;
    private final FeatureContextService contexts;

    public PomodoroHandlerImpl(PomodoroService pomodoro, FeatureContextService contexts) {
        this.pomodoro = pomodoro;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.POMODORO;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        var started = begin(message);
        if (started.isPresent()) return started;
        // Tạm dừng cả tiếng rồi quay lại vẫn điều khiển được
        var controlled = CONTROL.matcher(message.folded()).matches()
                ? pomodoro.current(message.userId()).filter(s -> s.getStatus() != SessionStatus.WAITING).flatMap(s -> running(message, s))
                : Optional.<FeatureResult>empty();
        return controlled.or(() -> report(message, false));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var started = begin(message);
        if (started.isPresent()) return started;
        var session = pomodoro.current(message.userId());
        var change = session.isEmpty() ? Optional.<FeatureResult>empty()
                : session.get().getStatus() == SessionStatus.WAITING ? afterRound(message, session.get()) : running(message, session.get());
        return change.or(() -> report(message, true));
    }

    // ------------------------------------------------------------------ bắt đầu

    private Optional<FeatureResult> begin(FeatureMessage message) {
        String said = message.folded();
        if (START_PLAIN.matcher(said).matches()) return Optional.of(start(message, null, PomodoroConstants.MINUTES));
        Matcher study = STUDY.matcher(said);
        if (NOT_FOCUS.matcher(said).matches()) return Optional.empty();
        if (study.matches()) return Optional.of(start(message, message.original(study, 1), Integer.parseInt(study.group(2))));
        Matcher first = START_TASK_FIRST.matcher(said);
        if (first.matches()) return Optional.of(start(message, message.original(first, 1), Integer.parseInt(first.group(2))));
        Matcher start = START.matcher(said);
        return start.matches() ? Optional.of(start(message, message.original(start, 2), Integer.parseInt(start.group(1)))) : Optional.empty();
    }

    private FeatureResult start(FeatureMessage message, String task, int wanted) {
        int rounds = 1;
        String name = task;
        if (task != null) {
            Matcher count = ROUNDS.matcher(ChatLanguage.fold(task));
            if (count.find()) {
                rounds = rounds(count.group(1));
                name = task.substring(0, count.start()).strip();
            }
        }
        return start(message, name == null || name.isBlank() ? PomodoroMessages.DEFAULT_TASK
                : name, Math.clamp(wanted, PomodoroConstants.MIN_MINUTES, PomodoroConstants.MAX_MINUTES), rounds,
                PomodoroConstants.REST_MINUTES);
    }

    private FeatureResult start(FeatureMessage message, String task, int minutes, int rounds, int rest) {
        var s = pomodoro.start(message, task, minutes, rounds, rest);
        contexts.open(message.accountId(), kind());
        return FeatureResult.of(PomodoroCodes.FOCUS_START).with(ResultFields.ITEM, task).with(ResultFields.MINUTES, minutes)
                .say(PomodoroMessages.STARTED.formatted(task, VnFormat.duration(minutes), end(message, s),
                rounds > 1 ? PomodoroMessages.ROUNDS.formatted(rounds, VnFormat.duration(rest)) : ""));
    }

    private static int rounds(String said) {
        int n = switch (said) { case PomodoroWords.HAI -> 2; case PomodoroWords.BA -> 3; case PomodoroWords.BON ->
                4; case PomodoroWords.NAM -> 5; default -> Integer.parseInt(said); };
        return Math.clamp(n, 1, PomodoroConstants.MAX_ROUNDS);
    }

    private static String end(FeatureMessage message, FocusSession s) {
        return s.getEndsAt() == null ? "" : VnFormat.time(LocalTime.ofInstant(Instant.ofEpochSecond(s.getEndsAt()), message.context().user().zone()));
    }

    private static long now(FeatureMessage message) {
        return message.now().atZone(message.context().user().zone()).toEpochSecond();
    }

    private static String minutes(long seconds) {
        return VnFormat.duration(Math.max(1, Math.ceilDiv(seconds, 60L)));
    }

    // ------------------------------------------------------------------ đang chạy

    private Optional<FeatureResult> running(FeatureMessage message, FocusSession s) {
        String said = message.folded();
        contexts.open(message.accountId(), kind());
        if (s.getStatus() == SessionStatus.RESTING) {
            var next = afterRound(message, s);
            if (next.isPresent()) return next;
        }
        if (LEFT.matcher(said).matches()) return Optional.of(left(message, s));
        if (WHICH_ROUND.matcher(said).matches()) return Optional.of(left(message, s).with(ResultFields.FIELD, "round"));
        if (PAUSE.matcher(said).matches() && s.getStatus() == SessionStatus.RUNNING) {
            pomodoro.change(s, x -> x.pause(now(message)));
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_PAUSE).say(PomodoroMessages.PAUSED.formatted(minutes(s.left(now(message))))));
        }
        if (RESTART.matcher(said).matches()) return Optional.of(set(message, s, x -> x.run(now(message))).as(PomodoroCodes.FOCUS_RESTART));
        if (RESUME.matcher(said).matches() && s.getStatus() == SessionStatus.PAUSED) {
            pomodoro.change(s, x -> x.resume(now(message)));
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_RESUME).say(PomodoroMessages.RESUMED.formatted(s.getTask(), end(message, s))));
        }
        if (STOP.matcher(said).matches()) return Optional.of(stop(message, s));
        if (DONE_EARLY.matcher(said).matches()) {
            int done = pomodoro.finish(s, SessionStatus.DONE);
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_FINISH).say(PomodoroMessages.FINISHED.formatted(s.getTask(), VnFormat.duration(done))));
        }
        return adjust(message, s);
    }

    private Optional<FeatureResult> adjust(FeatureMessage message, FocusSession s) {
        String said = message.folded();
        if (MUTE.matcher(said).matches()) {
            pomodoro.change(s, x -> x.setMuted(true));
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_SET).with(ResultFields.MUTE, true).say(PomodoroMessages.MUTED));
        }
        Matcher more = EXTEND.matcher(said);
        if (more.matches()) {
            int extra = Integer.parseInt(more.group(1));
            return Optional.of(set(message, s, x -> x.lengthen(Math.min(x.getMinutes() + extra, PomodoroConstants.MAX_MINUTES)))
                    .as(PomodoroCodes.FOCUS_EXTEND).with(ResultFields.MINUTES, extra));
        }
        Matcher rounds = ROUNDS.matcher(said);
        Matcher rest = REST.matcher(said);
        boolean hasRounds = rounds.find();
        boolean hasRest = rest.matches();
        if (hasRounds || hasRest) return Optional.of(set(message, s, x -> {
            if (hasRounds) x.setRounds(Math.max(x.getRoundNo(), rounds(rounds.group(1))));
            if (hasRest) x.setRestMinutes(Integer.parseInt(rest.group(1)));
        }).with(ResultFields.ROUNDS, hasRounds ? rounds(rounds.group(1)) : null).with(ResultFields.REST, hasRest ? rest.group(1) : null));
        Matcher length = NEW_LENGTH.matcher(said);
        if (length.matches()) return Optional.of(set(message, s,
                x -> x.lengthen(Math.clamp(Integer.parseInt(length.group(1)), PomodoroConstants.MIN_MINUTES,
                PomodoroConstants.MAX_MINUTES))).with(ResultFields.MINUTES, length.group(1)));
        Matcher task = CHANGE_TASK.matcher(said);
        return task.matches() ? Optional.of(set(message, s, x -> x.setTask(message.original(task, 1)))
                .with(ResultFields.ITEM, message.original(task, 1))) : Optional.empty();
    }

    private FeatureResult set(FeatureMessage message, FocusSession s, Consumer<FocusSession> change) {
        var x = pomodoro.change(s, change);
        return FeatureResult.of(PomodoroCodes.FOCUS_SET)
                .say(PomodoroMessages.CHANGED.formatted(x.getTask(), VnFormat.duration(x.getMinutes()), x.getRoundNo(), x.getRounds(),
                VnFormat.duration(x.getRestMinutes()), end(message, x)));
    }

    private FeatureResult left(FeatureMessage message, FocusSession s) {
        String left = minutes(s.left(now(message)));
        return FeatureResult.of(PomodoroCodes.FOCUS_STATUS).say(switch (s.getStatus()) {
            case RESTING -> PomodoroMessages.LEFT_REST.formatted(left, s.getRoundNo() + 1, Math.max(s.getRounds(), s.getRoundNo() + 1));
            case PAUSED -> PomodoroMessages.LEFT_PAUSED.formatted(s.getTask(), left);
            case RUNNING -> PomodoroMessages.LEFT.formatted(s.getTask(), left, s.getRoundNo(), s.getRounds());
            default -> PomodoroMessages.LEFT_NONE;
        });
    }

    private FeatureResult stop(FeatureMessage message, FocusSession s) {
        int done = pomodoro.finish(s, SessionStatus.STOPPED);
        contexts.open(message.accountId(), kind());
        return FeatureResult.of(PomodoroCodes.FOCUS_STOP)
                .say(PomodoroMessages.STOPPED.formatted(s.getTask(), done > 0 ? PomodoroMessages.COUNTED.formatted(VnFormat.duration(done))
                : ""));
    }

    // ------------------------------------------------------------------ hết giờ

    private Optional<FeatureResult> afterRound(FeatureMessage message, FocusSession s) {
        String said = message.folded();
        contexts.open(message.accountId(), kind());
        if (ENOUGH.matcher(said).matches() || STOP.matcher(said).matches()) {
            pomodoro.change(s, x -> x.end(SessionStatus.DONE));
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_END_DAY).say(PomodoroMessages.END_DAY.formatted(VnFormat.duration(total(today(message))))));
        }
        if (DONE_EARLY.matcher(said).matches()) {
            pomodoro.change(s, x -> x.end(SessionStatus.DONE));
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_FINISH).say(PomodoroMessages.END_DAY.formatted(VnFormat.duration(total(today(message))))));
        }
        if (AGAIN.matcher(said).matches()) return Optional.of(start(message, s.getTask(), s.getMinutes(), 1, s.getRestMinutes()));
        Matcher length = NEW_LENGTH.matcher(said);
        if (length.matches()) return Optional.of(start(message, s.getTask(), Integer.parseInt(length.group(1)), 1, s.getRestMinutes()));
        Matcher next = NEXT_TASK.matcher(said);
        if (next.matches()) return Optional.of(start(message, message.original(next, 1), s.getMinutes(), 1, s.getRestMinutes()));
        Matcher more = EXTEND.matcher(said);
        if (more.matches()) return Optional.of(start(message, s.getTask(), Integer.parseInt(more.group(1)), 1, s.getRestMinutes())
                .as(PomodoroCodes.FOCUS_EXTEND));
        Matcher rest = REST_THEN.matcher(said);
        if (rest.matches()) return Optional.of(rest(message, s, Integer.parseInt(rest.group(1))));
        return DISTRACTED.matcher(said).matches() ? Optional.of(FeatureResult.ask(PomodoroMessages.DISTRACTED)) : Optional.empty();
    }

    private FeatureResult rest(FeatureMessage message, FocusSession s, int minutes) {
        var x = pomodoro.change(s, y -> y.rest(minutes, now(message)));
        return FeatureResult.of(PomodoroCodes.FOCUS_REST).with(ResultFields.MINUTES, minutes)
                .say(PomodoroMessages.RESTING.formatted(VnFormat.duration(minutes), end(message, x)));
    }

    // ------------------------------------------------------------------ thống kê

    private List<FocusRound> today(FeatureMessage message) {
        return pomodoro.rounds(message.context(), message.today(), message.today().plusDays(1));
    }

    private static int total(List<FocusRound> rounds) {
        return rounds.stream().mapToInt(FocusRound::getMinutes).sum();
    }

    /** talking: đang nói về đếm giờ nên câu cụt cũng hiểu. */
    private Optional<FeatureResult> report(FeatureMessage message, boolean talking) {
        String said = message.folded();
        LocalDate today = message.today();
        if (TODAY.matcher(said).matches() && (talking
                || said.contains(PomodoroWords.TAP_TRUNG))) return Optional.of(report(message, today, today, PomodoroMessages.TODAY,
                "today"));
        if (BEST_HOUR.matcher(said).matches()) return Optional.of(bestHour(message));
        Matcher goal = GOAL.matcher(said);
        if (goal.matches() && (talking || said.contains(PomodoroWords.TAP_TRUNG))) return Optional.of(setGoal(message, goal));
        if (!talking) return Optional.empty();
        contexts.open(message.accountId(), kind());
        if (YESTERDAY.matcher(said).matches()) return Optional.of(report(message, today.minusDays(1), today.minusDays(1),
                PomodoroMessages.YESTERDAY, "yesterday"));
        if (WEEK.matcher(said).matches()) return Optional.of(report(message, today.with(DayOfWeek.MONDAY), today, PomodoroMessages.THIS_WEEK, "week"));
        if (DISCARD.matcher(said).matches()) return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_DISCARD)
                .say(pomodoro.discardLast(message.userId()).map(m -> PomodoroMessages.DISCARDED.formatted(VnFormat.duration(m)))
                .orElse(PomodoroMessages.DISCARD_NONE)));
        if (GOAL_OFF.matcher(said).matches()) {
            pomodoro.setGoal(message.userId(), 0);
            return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_GOAL).with(ResultFields.OFF, true).say(PomodoroMessages.GOAL_OFF));
        }
        if (GOAL_CHECK.matcher(said).matches()) return Optional.of(goalCheck(message));
        if (LEFT.matcher(said).matches()) return Optional.of(FeatureResult.of(PomodoroCodes.FOCUS_STATUS).say(PomodoroMessages.LEFT_NONE));
        Matcher task = BY_TASK.matcher(said);
        return task.matches() ? Optional.of(byTask(message, message.original(task, 1))) : Optional.empty();
    }

    private FeatureResult report(FeatureMessage message, LocalDate from, LocalDate to, String title, String range) {
        var rounds = pomodoro.rounds(message.context(), from, to.plusDays(1));
        contexts.open(message.accountId(), kind());
        var result = FeatureResult.of(PomodoroCodes.FOCUS_REPORT).with(ResultFields.RANGE, range);
        if (rounds.isEmpty()) return result.say(PomodoroMessages.REPORT_NONE.formatted(title));
        Map<String, Integer> byTask = new LinkedHashMap<>();
        rounds.forEach(r -> byTask.merge(r.getTask(), r.getMinutes(), Integer::sum));
        String lines = byTask.entrySet().stream().map(e ->
                PomodoroMessages.REPORT_LINE.formatted(e.getKey(), VnFormat.duration(e.getValue()))).collect(Collectors.joining());
        return result.say(PomodoroMessages.REPORT.formatted(title, VnFormat.duration(total(rounds)), rounds.size(), lines));
    }

    private FeatureResult byTask(FeatureMessage message, String task) {
        var rounds = pomodoro.rounds(message.context(), LocalDate.EPOCH, message.today().plusDays(1)).stream()
                .filter(r -> ChatLanguage.fold(r.getTask()).contains(ChatLanguage.fold(task))).toList();
        var result = FeatureResult.of(PomodoroCodes.FOCUS_REPORT).with(ResultFields.ITEM, task);
        return result.say(rounds.isEmpty() ? PomodoroMessages.REPORT_NONE.formatted(task)
                : PomodoroMessages.REPORT.formatted(task, VnFormat.duration(total(rounds)), rounds.size(), ""));
    }

    private FeatureResult setGoal(FeatureMessage message, Matcher goal) {
        double amount = Double.parseDouble(goal.group(1).replace(',', '.')) + (goal.group(3) == null ? 0 : 0.5);
        int minutes = Math.clamp(Math.round(goal.group(2).equals(PomodoroWords.PHUT) ? amount : amount * 60),
                PomodoroConstants.MIN_MINUTES, PomodoroConstants.MAX_GOAL_MINUTES);
        pomodoro.setGoal(message.userId(), minutes);
        contexts.open(message.accountId(), kind());
        return FeatureResult.of(PomodoroCodes.FOCUS_GOAL).with(ResultFields.MINUTES, minutes)
                .say(PomodoroMessages.GOAL_SET.formatted(VnFormat.duration(minutes), VnFormat.duration(total(today(message)))));
    }

    private FeatureResult goalCheck(FeatureMessage message) {
        int done = total(today(message));
        var goal = pomodoro.goal(message.userId());
        var result = FeatureResult.of(PomodoroCodes.FOCUS_REPORT).with(ResultFields.FIELD, "goal");
        if (goal.isEmpty()) return result.say(PomodoroMessages.GOAL_NONE.formatted(VnFormat.duration(done)));
        String of = VnFormat.duration(goal.get());
        return result.say(done >= goal.get() ? PomodoroMessages.GOAL_REACHED.formatted(VnFormat.duration(done), of)
                : PomodoroMessages.GOAL_LEFT.formatted(VnFormat.duration(done), of, VnFormat.duration(goal.get() - done)));
    }

    private FeatureResult bestHour(FeatureMessage message) {
        Map<Integer, Integer> hours = new LinkedHashMap<>();
        for (var r : pomodoro.rounds(message.context(), LocalDate.EPOCH, message.today().plusDays(1)))
            hours.merge(LocalTime.ofInstant(Instant.ofEpochSecond(r.getStartedAt()), message.context().user().zone()).getHour(), r.getMinutes(), Integer::sum);
        return FeatureResult.of(PomodoroCodes.FOCUS_REPORT).with(ResultFields.FIELD, "best_hour")
                .say(hours.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(e -> PomodoroMessages.BEST_HOUR.formatted(e.getKey(), e.getKey() + 1, VnFormat.duration(e.getValue())))
                        .orElse(PomodoroMessages.BEST_HOUR_NONE));
    }
}
