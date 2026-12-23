package vn.botnhacviec.feature.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Tin hẹn giờ gửi vào nhóm. */
@Entity
@Table(name = "group_notice")
public class GroupNotice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "text_enc", nullable = false, length = 4000)
    private String text;

    @Column(name = "fire_at", nullable = false)
    private long fireAt;

    @Column(nullable = false)
    private boolean sent;

    protected GroupNotice() {
    }

    public GroupNotice(Long workspaceId, String text, long fireAt) {
        this.workspaceId = workspaceId;
        this.text = text;
        this.fireAt = fireAt;
    }

    public Long getId() { return id; }

    public Long getWorkspaceId() { return workspaceId; }

    public String getText() { return text; }

    public long getFireAt() { return fireAt; }

    public boolean isSent() { return sent; }

    public void setSent(boolean sent) { this.sent = sent; }
}
