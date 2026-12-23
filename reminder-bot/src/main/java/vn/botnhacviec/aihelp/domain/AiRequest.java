package vn.botnhacviec.aihelp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một câu đã gửi cho AI, sau khi che tên và số. */
@Entity
@Table(name = "ai_request")
public class AiRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "asked_on", nullable = false)
    private LocalDate askedOn;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "masked_enc", nullable = false, length = 4000)
    private String masked;

    @Column(nullable = false)
    private boolean understood;

    protected AiRequest() {
    }

    public AiRequest(Long userId, LocalDate askedOn, String masked) {
        this.userId = userId;
        this.askedOn = askedOn;
        this.masked = masked;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public LocalDate getAskedOn() { return askedOn; }

    public String getMasked() { return masked; }

    public boolean isUnderstood() { return understood; }

    public void setUnderstood(boolean understood) { this.understood = understood; }
}
