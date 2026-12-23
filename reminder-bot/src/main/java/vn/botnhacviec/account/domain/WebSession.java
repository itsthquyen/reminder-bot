package vn.botnhacviec.account.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Phiên đăng nhập của trình duyệt (lưu mã băm của token). */
@Entity
@Table(name = "web_session")
public class WebSession {

    @Id
    @Column(name = "token_hash", length = 64)
    private String tokenHash;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    @Column(name = "remember_device", nullable = false)
    private boolean remember;

    protected WebSession() {
    }

    public WebSession(String tokenHash, Long userId, Instant now, Instant expiresAt, boolean remember) {
        this.remember = remember;
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.createdAt = now;
        this.expiresAt = expiresAt;
        this.lastSeenAt = now;
    }

    public Long getUserId() {
        return userId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void seen(Instant now) {
        this.lastSeenAt = now;
    }
}
