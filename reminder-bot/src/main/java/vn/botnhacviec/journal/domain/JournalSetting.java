package vn.botnhacviec.journal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;

/** Giờ hỏi mỗi tối và câu hỏi đã tới đâu. */
@Entity
@Table(name = "journal_setting")
public class JournalSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    /** null là không hỏi. */
    @Column(name = "ask_at")
    private LocalTime askAt;

    @Column(name = "weekend_only", nullable = false)
    private boolean weekendOnly;

    @Column(name = "prompt_no", nullable = false)
    private int promptNo;

    /** Số lần liền không trả lời. */
    @Column(nullable = false)
    private int skipped;

    @Column(name = "asked_on")
    private LocalDate askedOn;

    @Column(name = "asked_at")
    private Long askedAt;

    protected JournalSetting() {
    }

    public JournalSetting(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() { return userId; }

    public LocalTime getAskAt() { return askAt; }

    public void setAskAt(LocalTime askAt) { this.askAt = askAt; }

    public boolean isWeekendOnly() { return weekendOnly; }

    public void setWeekendOnly(boolean weekendOnly) { this.weekendOnly = weekendOnly; }

    public int getPromptNo() { return promptNo; }

    public void setPromptNo(int promptNo) { this.promptNo = promptNo; }

    public int getSkipped() { return skipped; }

    public void setSkipped(int skipped) { this.skipped = skipped; }

    public LocalDate getAskedOn() { return askedOn; }

    public void setAskedOn(LocalDate askedOn) { this.askedOn = askedOn; }

    public Long getAskedAt() { return askedAt; }

    public void setAskedAt(Long askedAt) { this.askedAt = askedAt; }
}
