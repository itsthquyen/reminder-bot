package vn.botnhacviec.voicereply.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.voicereply.constants.VoiceMode;

/** Lựa chọn nghe bot trả lời của một người. */
@Entity
@Table(name = "voice_setting")
public class VoiceSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private VoiceMode mode = VoiceMode.ALWAYS;

    /** Phần trăm, 100 là bình thường. */
    @Column(nullable = false)
    private int speed = 100;

    @Column(nullable = false)
    private int volume = 100;

    @Column(name = "short_only", nullable = false)
    private boolean shortOnly;

    @Column(name = "hide_amount", nullable = false)
    private boolean hideAmount;

    protected VoiceSetting() {
    }

    public VoiceSetting(Long userId) {
        this.userId = userId;
    }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public VoiceMode getMode() { return mode; }

    public void setMode(VoiceMode mode) { this.mode = mode; }

    public int getSpeed() { return speed; }

    public void setSpeed(int speed) { this.speed = speed; }

    public int getVolume() { return volume; }

    public void setVolume(int volume) { this.volume = volume; }

    public boolean isShortOnly() { return shortOnly; }

    public void setShortOnly(boolean shortOnly) { this.shortOnly = shortOnly; }

    public boolean isHideAmount() { return hideAmount; }

    public void setHideAmount(boolean hideAmount) { this.hideAmount = hideAmount; }
}
