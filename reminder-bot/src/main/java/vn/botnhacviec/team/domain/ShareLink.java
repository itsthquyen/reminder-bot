package vn.botnhacviec.team.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Link xem tiến độ nhóm (chỉ đọc), có hạn dùng. */
@Entity
@Table(name = "share_link")
public class ShareLink {

    @Id
    @Column(length = 64)
    private String token;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ShareLink() {
    }

    public ShareLink(String token, Long workspaceId, Long createdBy, Instant expiresAt, Instant now) {
        this.token = token;
        this.workspaceId = workspaceId;
        this.createdBy = createdBy;
        this.expiresAt = expiresAt;
        this.createdAt = now;
    }

    public String getToken() {
        return token;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
