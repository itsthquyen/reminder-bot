package vn.botnhacviec.team.domain;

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

import java.time.Instant;

/** Một việc được giao trong nhóm. */
@Entity
@Table(name = "task")
public class Task {

    public enum Status { TODO, DONE, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    private Instant deadline;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Status status = Status.TODO;

    @Column(name = "done_at")
    private Instant doneAt;

    @Column(name = "overdue_notified_at")
    private Instant overdueNotifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Task() {
    }

    public Task(Long workspaceId, String title, Long assigneeId, Long createdBy, Instant deadline, Instant now) {
        this.workspaceId = workspaceId;
        this.title = title;
        this.assigneeId = assigneeId;
        this.createdBy = createdBy;
        this.deadline = deadline;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }

    public boolean isOverdue(Instant now) {
        return status == Status.TODO && deadline != null && deadline.isBefore(now);
    }

    public void reschedule(Instant newDeadline) {
        deadline=newDeadline;
        overdueNotifiedAt=null;
    }

    public void complete(Instant now) {
        this.status = Status.DONE;
        this.doneAt = now;
    }

    public void cancel() {
        this.status = Status.CANCELLED;
    }

    public void markOverdueNotified(Instant now) {
        this.overdueNotifiedAt = now;
    }

    public void reassign(Long userId) {
        this.assigneeId = userId;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public String getTitle() {
        return title;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getDoneAt() {
        return doneAt;
    }

    public Instant getOverdueNotifiedAt() {
        return overdueNotifiedAt;
    }
}
