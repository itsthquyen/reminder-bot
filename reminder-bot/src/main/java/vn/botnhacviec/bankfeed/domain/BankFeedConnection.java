package vn.botnhacviec.bankfeed.domain;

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
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.FeedDirection;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một tài khoản ngân hàng đang nối. */
@Entity
@Table(name = "bank_feed_connection")
public class BankFeedConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 40)
    private String bank;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "secret_enc", nullable = false, length = 400)
    private String secret;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "min_amount", nullable = false)
    private long minAmount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 4)
    private FeedDirection direction = FeedDirection.ALL;

    @Column(nullable = false)
    private boolean quiet;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private FeedChannel channel = FeedChannel.SEPAY;

    /** Ngày gần nhất đã báo người dùng là có tin không đọc được. */
    @Column(name = "unread_on")
    private LocalDate unreadOn;

    @Column(name = "last_event_at")
    private Long lastEventAt;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected BankFeedConnection() {
    }

    public BankFeedConnection(Long userId, String bank, FeedChannel channel, String tokenHash, String secret, long createdAt) {
        this.userId = userId;
        this.bank = bank;
        this.channel = channel;
        this.tokenHash = tokenHash;
        this.secret = secret;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getBank() { return bank; }

    public String getTokenHash() { return tokenHash; }

    public String getSecret() { return secret; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }

    public long getMinAmount() { return minAmount; }

    public void setMinAmount(long minAmount) { this.minAmount = minAmount; }

    public FeedDirection getDirection() { return direction; }

    public void setDirection(FeedDirection direction) { this.direction = direction; }

    public boolean isQuiet() { return quiet; }

    public void setQuiet(boolean quiet) { this.quiet = quiet; }

    public FeedChannel getChannel() { return channel; }

    public LocalDate getUnreadOn() { return unreadOn; }

    public void setUnreadOn(LocalDate unreadOn) { this.unreadOn = unreadOn; }

    public Long getLastEventAt() { return lastEventAt; }

    public void setLastEventAt(Long lastEventAt) { this.lastEventAt = lastEventAt; }

    public long getCreatedAt() { return createdAt; }
}
