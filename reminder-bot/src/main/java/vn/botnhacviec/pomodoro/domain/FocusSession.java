package vn.botnhacviec.pomodoro.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.pomodoro.constants.PomodoroConstants;
import vn.botnhacviec.pomodoro.constants.SessionStatus;

/** Một lượt đếm giờ, gồm một hoặc nhiều hiệp. Thời điểm tính bằng giây UTC. */
@Entity
@Table(name = "focus_session")
public class FocusSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "task_enc", nullable = false, length = 1000)
    private String task;

    @Column(nullable = false)
    private int minutes;

    @Column(name = "rest_minutes", nullable = false)
    private int restMinutes = PomodoroConstants.REST_MINUTES;

    @Column(nullable = false)
    private int rounds = 1;

    @Column(name = "round_no", nullable = false)
    private int roundNo = 1;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private SessionStatus status = SessionStatus.RUNNING;

    @Column(nullable = false)
    private boolean muted;

    @Column(name = "started_at", nullable = false)
    private long startedAt;

    @Column(name = "ends_at")
    private Long endsAt;

    @Column(name = "left_seconds")
    private Long leftSeconds;

    protected FocusSession() {
    }

    public FocusSession(Long userId, Long accountId, String task, int minutes, long now) {
        this.userId = userId;
        this.accountId = accountId;
        this.task = task;
        this.minutes = minutes;
        run(now);
    }

    /** Bắt đầu hiệp hiện tại từ đầu. */
    public void run(long now) {
        status = SessionStatus.RUNNING;
        startedAt = now;
        endsAt = now + minutes * TimeUnits.SECONDS_PER_MINUTE;
        leftSeconds = null;
    }

    public void rest(int restFor, long now) {
        status = SessionStatus.RESTING;
        endsAt = now + restFor * TimeUnits.SECONDS_PER_MINUTE;
    }

    public void pause(long now) {
        leftSeconds = Math.max(0, endsAt - now);
        endsAt = null;
        status = SessionStatus.PAUSED;
    }

    public void resume(long now) {
        endsAt = now + (leftSeconds == null ? minutes * TimeUnits.SECONDS_PER_MINUTE : leftSeconds);
        leftSeconds = null;
        status = SessionStatus.RUNNING;
    }

    public void end(SessionStatus how) {
        status = how;
        endsAt = null;
        leftSeconds = null;
    }

    /** Đổi độ dài hiệp đang chạy, tính từ lúc bắt đầu hiệp. */
    public void lengthen(int newMinutes) {
        if (endsAt != null) endsAt += (newMinutes - minutes) * TimeUnits.SECONDS_PER_MINUTE;
        minutes = newMinutes;
    }

    public long left(long now) {
        return status == SessionStatus.PAUSED ? leftSeconds : endsAt == null ? 0 : Math.max(0, endsAt - now);
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public Long getAccountId() { return accountId; }

    public String getTask() { return task; }

    public void setTask(String task) { this.task = task; }

    public int getMinutes() { return minutes; }

    public void setMinutes(int minutes) { this.minutes = minutes; }

    public int getRestMinutes() { return restMinutes; }

    public void setRestMinutes(int restMinutes) { this.restMinutes = restMinutes; }

    public int getRounds() { return rounds; }

    public void setRounds(int rounds) { this.rounds = rounds; }

    public int getRoundNo() { return roundNo; }

    public void setRoundNo(int roundNo) { this.roundNo = roundNo; }

    public SessionStatus getStatus() { return status; }

    public void setMuted(boolean muted) { this.muted = muted; }

    public boolean isMuted() { return muted; }

    public long getStartedAt() { return startedAt; }

    public Long getEndsAt() { return endsAt; }
}
