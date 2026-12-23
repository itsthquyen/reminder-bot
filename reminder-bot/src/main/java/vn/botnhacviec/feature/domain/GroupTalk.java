package vn.botnhacviec.feature.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.feature.constants.FeatureKind;

/** Ngữ cảnh đang nói của một nhóm. */
@Entity
@Table(name = "group_talk")
public class GroupTalk {

    @Id
    @Column(name = "workspace_id")
    private Long workspaceId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private FeatureKind kind;

    @Column(nullable = false, length = 30)
    private String step;

    @Column(name = "talk_value", nullable = false, length = 400)
    private String talkValue;

    @Column(name = "expires_at", nullable = false)
    private long expiresAt;

    protected GroupTalk() {
    }

    public GroupTalk(Long workspaceId, FeatureKind kind, String step, String talkValue, long expiresAt) {
        this.workspaceId = workspaceId;
        this.kind = kind;
        this.step = step;
        this.talkValue = talkValue;
        this.expiresAt = expiresAt;
    }

    public FeatureKind getKind() { return kind; }

    public void setKind(FeatureKind kind) { this.kind = kind; }

    public String getStep() { return step; }

    public void setStep(String step) { this.step = step; }

    public String getTalkValue() { return talkValue; }

    public void setTalkValue(String talkValue) { this.talkValue = talkValue; }

    public long getExpiresAt() { return expiresAt; }

    public void setExpiresAt(long expiresAt) { this.expiresAt = expiresAt; }
}
