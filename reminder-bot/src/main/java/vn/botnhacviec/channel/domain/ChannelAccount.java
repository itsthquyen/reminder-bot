package vn.botnhacviec.channel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.constants.OutgoingMessageMessages;

import java.time.Instant;

/** Tài khoản của người dùng trên một nền tảng chat. Một người có thể có nhiều tài khoản. */
@Entity
@Table(name = "channel_account")
public class ChannelAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Channel channel;

    @Column(name = "external_user_id", nullable = false, length = 100)
    private String externalUserId;

    @Column(name = "external_chat_id", nullable = false, length = 100)
    private String externalChatId;

    @Column(name = "last_inbound_at")
    private Instant lastInboundAt;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(nullable = false)
    private boolean blocked;

    @Column(length = 100)
    private String username;

    /** false = người dùng chưa nhắn riêng với bot (chỉ gặp trong nhóm) → không nhắn riêng được. */
    @Column(name = "dm_open", nullable = false)
    private boolean dmOpen = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChannelAccount() {
    }

    public ChannelAccount(Long userId, Channel channel, String externalUserId, String externalChatId,
                          boolean primary, Instant createdAt) {
        this.userId = userId;
        this.channel = channel;
        this.externalUserId = externalUserId;
        this.externalChatId = externalChatId;
        this.primary = primary;
        this.createdAt = createdAt;
    }

    /** Ghi nhận người dùng vừa nhắn RIÊNG tới bot. */
    public void touchInbound(String chatId, Instant at) {
        this.externalChatId = chatId;
        this.lastInboundAt = at;
        this.blocked = false;
        this.dmOpen = true;
    }

    /** Hiển thị khi nhắc tên trong nhóm: "@username" nếu có. */
    public String mention(String fallbackName) {
        if (username != null && !username.isBlank()) {
            return "@" + username;
        }
        return fallbackName == null || fallbackName.isBlank() ? OutgoingMessageMessages.UNKNOWN_NAME : fallbackName;
    }

    public void moveTo(Long newUserId) {
        this.userId = newUserId;
        this.primary = false;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isDmOpen() {
        return dmOpen;
    }

    public void setDmOpen(boolean dmOpen) {
        this.dmOpen = dmOpen;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getExternalUserId() {
        return externalUserId;
    }

    public String getExternalChatId() {
        return externalChatId;
    }

    public Instant getLastInboundAt() {
        return lastInboundAt;
    }

    public boolean isPrimary() {
        return primary;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }
}
