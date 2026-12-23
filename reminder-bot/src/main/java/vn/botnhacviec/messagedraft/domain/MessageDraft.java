package vn.botnhacviec.messagedraft.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Tin đã soạn, giữ để gửi sau hoặc làm mẫu. */
@Entity
@Table(name = "message_draft")
public class MessageDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "text_enc", nullable = false, length = 8000)
    private String text;

    @Column(nullable = false)
    private boolean template;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected MessageDraft() {
    }

    public MessageDraft(Long userId, String text, boolean template, long createdAt) {
        this.userId = userId;
        this.text = text;
        this.template = template;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getText() { return text; }

    public boolean isTemplate() { return template; }

    public long getCreatedAt() { return createdAt; }
}
