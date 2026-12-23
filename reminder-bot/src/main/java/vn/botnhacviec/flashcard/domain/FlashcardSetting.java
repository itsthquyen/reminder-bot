package vn.botnhacviec.flashcard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "flashcard_setting")
public class FlashcardSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "reminder_id")
    private Long reminderId;

    protected FlashcardSetting() {
    }

    public FlashcardSetting(Long userId) {
        this.userId = userId;
    }

    public Long getReminderId() { return reminderId; }

    public void setReminderId(Long reminderId) { this.reminderId = reminderId; }
}
