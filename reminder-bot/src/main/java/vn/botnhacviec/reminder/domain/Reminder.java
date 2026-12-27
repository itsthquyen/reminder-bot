package vn.botnhacviec.reminder.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.language.dto.Recurrence;

import java.time.Instant;

@Entity
@Table(name = "reminder")
public class Reminder {

    public enum Status {
        /** Chờ đến giờ gửi. */
        PENDING,
        /** Scheduler đang gửi (đã "nhận việc"). */
        SENDING,
        /** Đã gửi nhắc một lần, chờ người dùng bấm Xong. */
        SENT,
        DONE,
        CANCELLED,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "target_account_id")
    private Long targetAccountId;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(name = "source_text", length = 1000)
    private String sourceText;

    @Column(name = "event_at", nullable = false)
    private Instant eventAt;

    @Column(name = "fire_at", nullable = false)
    private Instant fireAt;

    @Column(length = 100)
    private String recurrence;

    @Column(name = "remind_before_minutes")
    private Integer remindBeforeMinutes;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;
    @Column(name = "buffer_minutes")
    private Integer bufferMinutes;

    public Integer getDurationMinutes() { return durationMinutes; }
    public int getBufferMinutes() { return bufferMinutes == null ? 0 : bufferMinutes; }

    public void setWindow(Integer duration, int buffer) {
        durationMinutes = duration;
        bufferMinutes = buffer;
    }

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(name = "snooze_count", nullable = false)
    private int snoozeCount;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    @Column(name = "debt_id")
    private Long debtId;

    public Long getDebtId() { return debtId; }
    public void setDebtId(Long value) { debtId=value; }

    @Column(name = "group_task_id")
    private Long groupTaskId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Reminder() {
    }

    public Reminder(Long workspaceId, Long userId, Long targetAccountId, String content, String sourceText,
                    Instant eventAt, Instant fireAt, Recurrence recurrence, Integer remindBeforeMinutes, Instant now) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        this.targetAccountId = targetAccountId;
        this.content = content;
        this.sourceText = sourceText;
        this.eventAt = eventAt;
        this.fireAt = fireAt;
        this.recurrence = recurrence == null ? null : recurrence.encode();
        this.remindBeforeMinutes = remindBeforeMinutes;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Nhắc sinh ra từ một việc nhóm. */
    public static Reminder forTask(Long workspaceId, Long userId, Long targetAccountId, String content,
                                   Instant eventAt, Instant fireAt, Integer remindBeforeMinutes, Long taskId,
                                   Instant now) {
        Reminder r = new Reminder(workspaceId, userId, targetAccountId, content, null, eventAt, fireAt, null,
                remindBeforeMinutes, now);
        r.groupTaskId = taskId;
        return r;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getGroupTaskId() {
        return groupTaskId;
    }

    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }

    public Recurrence recurrenceRule() {
        return Recurrence.decode(recurrence);
    }

    public boolean isRecurring() {
        return recurrence != null;
    }

    /** Đặt lại lịch: thời điểm việc mới + thời điểm gửi mới, trạng thái về PENDING. */
    public void schedule(Instant eventAt, Instant fireAt) {
        this.eventAt = eventAt;
        this.fireAt = fireAt;
        this.status = Status.PENDING;
        this.attempts = 0;
        this.claimedAt = null;
    }

    public void snooze(Instant fireAt) {
        this.eventAt = fireAt;
        this.fireAt = fireAt;
        this.status = Status.PENDING;
        this.snoozeCount++;
        this.attempts = 0;
        this.claimedAt = null;
    }

    public void claim(Instant now) {
        this.status = Status.SENDING;
        this.claimedAt = now;
    }

    /** Nhắc lặp vừa gửi xong → chuyển sang lần kế tiếp. */
    public void advanceRecurring(Instant nextEvent, Instant nextFire, Instant now) {
        schedule(nextEvent, nextFire);
        this.lastSentAt = now;
    }

    public void markSent(Instant now) {
        this.status = Status.SENT;
        this.lastSentAt = now;
        this.claimedAt = null;
    }

    /** Gửi lỗi: thử lại sau {@code retryAt}, quá số lần thì FAILED. */
    public void markFailed(Instant retryAt, int maxAttempts) {
        this.attempts++;
        this.claimedAt = null;
        if (attempts >= maxAttempts) {
            this.status = Status.FAILED;
        } else {
            this.status = Status.PENDING;
            this.fireAt = retryAt;
        }
    }

    /** Hoãn gửi (vd đang giờ yên lặng) mà không tính là lỗi. */
    public void deferTo(Instant fireAt) {
        this.status = Status.PENDING;
        this.fireAt = fireAt;
        this.claimedAt = null;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setRecurrence(Recurrence r) {
        this.recurrence = r == null ? null : r.encode();
    }

    public void setRemindBeforeMinutes(Integer remindBeforeMinutes) {
        this.remindBeforeMinutes = remindBeforeMinutes;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getTargetAccountId() {
        return targetAccountId;
    }

    public String getContent() {
        return content;
    }

    public String getSourceText() {
        return sourceText;
    }

    public Instant getEventAt() {
        return eventAt;
    }

    public Instant getFireAt() {
        return fireAt;
    }

    public String getRecurrence() {
        return recurrence;
    }

    public Integer getRemindBeforeMinutes() {
        return remindBeforeMinutes;
    }

    public Status getStatus() {
        return status;
    }

    public int getSnoozeCount() {
        return snoozeCount;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getLastSentAt() {
        return lastSentAt;
    }
}
