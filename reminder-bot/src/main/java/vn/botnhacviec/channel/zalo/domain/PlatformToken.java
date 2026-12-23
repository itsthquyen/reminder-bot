package vn.botnhacviec.channel.zalo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Token truy cập của nền tảng (vd Zalo OA). Refresh token đổi sau mỗi lần làm mới nên phải lưu DB. */
@Entity
@Table(name = "platform_token")
public class PlatformToken {

    @Id
    @Column(length = 50)
    private String name;

    @Column(name = "access_token", nullable = false, length = 2000)
    private String accessToken;

    @Column(name = "refresh_token", length = 2000)
    private String refreshToken;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlatformToken() {
    }

    public PlatformToken(String name) {
        this.name = name;
    }

    public void update(String accessToken, String refreshToken, Instant expiresAt, Instant now) {
        this.accessToken = accessToken;
        if (refreshToken != null && !refreshToken.isBlank()) {
            this.refreshToken = refreshToken;
        }
        this.expiresAt = expiresAt;
        this.updatedAt = now;
    }

    public String getName() {
        return name;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
