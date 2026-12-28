package vn.botnhacviec.pomodoro.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.pomodoro.constants.PomodoroConstants;
import vn.botnhacviec.pomodoro.constants.PomodoroMessages;
import vn.botnhacviec.pomodoro.constants.SessionStatus;
import vn.botnhacviec.pomodoro.domain.FocusGoal;
import vn.botnhacviec.pomodoro.domain.FocusRound;
import vn.botnhacviec.pomodoro.domain.FocusSession;
import vn.botnhacviec.pomodoro.repository.FocusGoalRepository;
import vn.botnhacviec.pomodoro.repository.FocusRoundRepository;
import vn.botnhacviec.pomodoro.repository.FocusSessionRepository;
import vn.botnhacviec.pomodoro.service.PomodoroService;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
public class PomodoroServiceImpl implements PomodoroService {

    private static final List<SessionStatus> OPEN = List.of(SessionStatus.RUNNING, SessionStatus.PAUSED, SessionStatus.RESTING, SessionStatus.WAITING);
    private static final List<SessionStatus> TICKING = List.of(SessionStatus.RUNNING, SessionStatus.RESTING);

    private final FocusSessionRepository sessions;
    private final FocusRoundRepository rounds;
    private final FocusGoalRepository goals;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final TransactionTemplate transactions;

    public PomodoroServiceImpl(FocusSessionRepository sessions, FocusRoundRepository rounds, FocusGoalRepository goals, UserNotificationService notifications,
                               AppUserRepository users, TimeProvider time, TransactionTemplate transactions) {
        this.sessions = sessions;
        this.rounds = rounds;
        this.goals = goals;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.transactions = transactions;
    }

    private long now() {
        return time.now().getEpochSecond();
    }

    @Override
    @Transactional
    public FocusSession start(FeatureMessage message, String task, int minutes, int count, int rest) {
        current(message.userId()).ifPresent(old -> finish(old, SessionStatus.STOPPED));
        var session = new FocusSession(message.userId(), message.accountId(), task, minutes, now());
        session.setRounds(count);
        session.setRestMinutes(rest);
        return sessions.save(session);
    }

    @Override
    public Optional<FocusSession> current(long userId) {
        return sessions.findFirstByUserIdAndStatusInOrderByIdDesc(userId, OPEN);
    }

    @Override
    @Transactional
    public FocusSession change(FocusSession session, Consumer<FocusSession> change) {
        change.accept(session);
        return sessions.save(session);
    }

    @Override
    @Transactional
    public int finish(FocusSession session, SessionStatus how) {
        boolean working = session.getStatus() == SessionStatus.RUNNING || session.getStatus() == SessionStatus.PAUSED;
        int done = working ? (int) (session.getMinutes() - Math.ceilDiv(session.left(now()), 60L)) : 0;
        if (done >= PomodoroConstants.MIN_COUNTED_MINUTES) rounds.save(new FocusRound(session.getUserId(), session.getTask(), session.getStartedAt(), done));
        change(session, s -> s.end(how));
        return done >= PomodoroConstants.MIN_COUNTED_MINUTES ? done : 0;
    }

    @Override
    public List<FocusRound> rounds(UserContext context, LocalDate from, LocalDate until) {
        ZoneId zone = context.user().zone();
        return rounds.findByUserIdAndStartedAtBetweenOrderById(context.user().getId(), from.atStartOfDay(zone).toEpochSecond(),
                until.atStartOfDay(zone).toEpochSecond() - 1);
    }

    @Override
    @Transactional
    public Optional<Integer> discardLast(long userId) {
        var last = rounds.findFirstByUserIdOrderByIdDesc(userId);
        last.ifPresent(rounds::delete);
        return last.map(FocusRound::getMinutes);
    }

    @Override
    public Optional<Integer> goal(long userId) {
        return goals.findById(userId).map(FocusGoal::getDailyMinutes);
    }

    @Override
    @Transactional
    public void setGoal(long userId, int minutes) {
        if (minutes == 0) goals.deleteById(userId);
        else goals.save(new FocusGoal(userId, minutes));
    }

    @Override
    public int sendDue() {
        int sent = 0;
        for (var due : sessions.findByStatusInAndEndsAtLessThanEqual(TICKING, now())) {
            Integer claimed = transactions.execute(tx -> sessions.claim(due.getId(), due.getEndsAt()));
            if (claimed == null || claimed == 0) continue;
            String text = transactions.execute(tx -> due.getStatus() == SessionStatus.RUNNING ? roundOver(due) : restOver(due));
            if (notifications.send(due.getUserId(), OutgoingMessage.of(text), FeatureKind.POMODORO, "", "")) sent++;
        }
        return sent;
    }

    private String roundOver(FocusSession s) {
        rounds.save(new FocusRound(s.getUserId(), s.getTask(), s.getStartedAt(), s.getMinutes()));
        boolean last = s.getRoundNo() >= s.getRounds();
        change(s, x -> {
            if (last) x.end(SessionStatus.WAITING);
            else x.rest(x.getRestMinutes(), now());
        });
        return PomodoroMessages.TIME_UP.formatted(s.getTask(), s.getRoundNo(), s.getRounds(), last ? PomodoroMessages.TIME_UP_LAST
                : PomodoroMessages.TIME_UP_REST.formatted(VnFormat.duration(s.getRestMinutes())));
    }

    private String restOver(FocusSession s) {
        change(s, x -> {
            x.setRoundNo(x.getRoundNo() + 1);
            x.setRounds(Math.max(x.getRounds(), x.getRoundNo()));
            x.run(now());
        });
        ZoneId zone = users.findById(s.getUserId()).orElseThrow().zone();
        return PomodoroMessages.REST_OVER.formatted(s.getRoundNo(), s.getRounds(), s.getTask(),
                VnFormat.time(LocalTime.ofInstant(Instant.ofEpochSecond(s.getEndsAt()), zone)));
    }
}
