package vn.botnhacviec.note.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Một ghi chú cá nhân (chữ hoặc ảnh). Các trường *Enc đã được mã hóa. */
@Entity
@Table(name = "note")
public class Note {

    public enum Kind { TEXT, PHOTO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Kind kind;

    @Column(name = "content_enc", length = 20000)
    private String contentEnc;

    @Column(name = "ai_text_enc", length = 20000)
    private String aiTextEnc;

    @Column(name = "media_channel", length = 20)
    private String mediaChannel;

    @Column(name = "media_ref", length = 300)
    private String mediaRef;

    @Column(name = "media_path", length = 500)
    private String mediaPath;

    @Column(name="media_bytes", nullable=false)
    private long mediaBytes;

    public void mediaBytes(long size) { this.mediaBytes = size; }

    @Column(name = "media_type", length = 50)
    private String mediaType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Note() {
    }

    public Note(Long userId, Kind kind, String contentEnc, Instant now) {
        this.userId = userId;
        this.kind = kind;
        this.contentEnc = contentEnc;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }

    public void attachMedia(String channel, String ref, String path, String type) {
        this.mediaChannel = channel;
        this.mediaRef = ref;
        this.mediaPath = path;
        this.mediaType = type;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Kind getKind() {
        return kind;
    }

    public void replaceContent(String encrypted) {
        this.contentEnc = encrypted;
    }

    public String getContentEnc() {
        return contentEnc;
    }

    public String getAiTextEnc() {
        return aiTextEnc;
    }

    public void setAiTextEnc(String aiTextEnc) {
        this.aiTextEnc = aiTextEnc;
    }

    public String getMediaChannel() {
        return mediaChannel;
    }

    public String getMediaRef() {
        return mediaRef;
    }

    public String getMediaPath() {
        return mediaPath;
    }

    public String getMediaType() {
        return mediaType;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
