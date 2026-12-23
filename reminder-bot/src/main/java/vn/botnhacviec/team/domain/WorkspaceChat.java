package vn.botnhacviec.team.domain;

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

import java.time.Instant;

/** Gắn một workspace nhóm với một nhóm chat (vd nhóm Telegram). */
@Entity
@Table(name = "workspace_chat")
public class WorkspaceChat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Channel channel;

    @Column(name = "external_chat_id", nullable = false, length = 100)
    private String externalChatId;

    @Column(length = 200)
    private String title;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WorkspaceChat() {
    }

    public WorkspaceChat(Long workspaceId, Channel channel, String externalChatId, String title, Instant now) {
        this.workspaceId = workspaceId;
        this.channel = channel;
        this.externalChatId = externalChatId;
        this.title = title;
        this.createdAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getWorkspaceId() {
        return workspaceId;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getExternalChatId() {
        return externalChatId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
