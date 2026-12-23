package vn.botnhacviec.teampoll.domain;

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
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.teampoll.constants.PollStatus;

/** Một cuộc bình chọn trong nhóm. */
@Entity
@Table(name = "team_poll")
public class TeamPoll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "question_enc", nullable = false, length = 2000)
    private String question;

    @Column(nullable = false)
    private boolean multiple;

    @Column(nullable = false)
    private boolean anonymous;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private PollStatus status = PollStatus.OPEN;

    @Column(name = "close_at")
    private Long closeAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected TeamPoll() {
    }

    public TeamPoll(Long workspaceId, String question, Long createdBy, long createdAt) {
        this.workspaceId = workspaceId;
        this.question = question;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getWorkspaceId() { return workspaceId; }

    public String getQuestion() { return question; }

    public boolean isMultiple() { return multiple; }

    public void setMultiple(boolean multiple) { this.multiple = multiple; }

    public boolean isAnonymous() { return anonymous; }

    public void setAnonymous(boolean anonymous) { this.anonymous = anonymous; }

    public PollStatus getStatus() { return status; }

    public void setStatus(PollStatus status) { this.status = status; }

    public Long getCloseAt() { return closeAt; }

    public void setCloseAt(Long closeAt) { this.closeAt = closeAt; }

    public Long getCreatedBy() { return createdBy; }

    public long getCreatedAt() { return createdAt; }
}
