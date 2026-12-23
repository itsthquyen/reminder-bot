package vn.botnhacviec.flashcard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;
import vn.botnhacviec.flashcard.dto.CardState;
import vn.botnhacviec.flashcard.utils.SpacedRepetitionCalculator;

import java.time.LocalDate;

@Entity
@Table(name = "flashcard")
public class Flashcard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "deck_id", nullable = false)
    private Long deckId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "front_enc", nullable = false, length = 1200)
    private String front;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "back_enc", nullable = false, length = 2800)
    private String back;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "example_enc", length = 2800)
    private String example;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "interval_days", nullable = false)
    private int intervalDays;

    @Column(name = "ease_percent", nullable = false)
    private int easePercent = SpacedRepetitionCalculator.START_EASE;

    @Column(nullable = false)
    private int repetitions;

    @Column(nullable = false)
    private int lapses;

    /** null là chưa học lần nào. */
    @Column(name = "introduced_on")
    private LocalDate introducedOn;

    @Column(name = "last_reviewed_on")
    private LocalDate lastReviewedOn;

    @Column(name = "last_reviewed_at")
    private Long lastReviewedAt;

    protected Flashcard() {
    }

    public Flashcard(Long userId, Long deckId, String front, String back, LocalDate dueOn) {
        this.userId = userId;
        this.deckId = deckId;
        this.front = front;
        this.back = back;
        this.dueOn = dueOn;
    }

    public CardState state() {
        return new CardState(dueOn, intervalDays, easePercent, repetitions, lapses);
    }

    public void apply(CardState state) {
        dueOn = state.dueOn();
        intervalDays = state.intervalDays();
        easePercent = state.easePercent();
        repetitions = state.repetitions();
        lapses = state.lapses();
    }

    public boolean isNew() {
        return introducedOn == null;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public Long getDeckId() { return deckId; }

    public void setDeckId(Long deckId) { this.deckId = deckId; }

    public String getFront() { return front; }

    public void setFront(String front) { this.front = front; }

    public String getBack() { return back; }

    public void setBack(String back) { this.back = back; }

    public String getExample() { return example; }

    public void setExample(String example) { this.example = example; }

    public LocalDate getDueOn() { return dueOn; }

    public void setDueOn(LocalDate dueOn) { this.dueOn = dueOn; }

    public int getLapses() { return lapses; }

    public LocalDate getIntroducedOn() { return introducedOn; }

    public Long getLastReviewedAt() { return lastReviewedAt; }

    /** Ghi lại một lượt ôn; lượt đầu tiên cũng là ngày bắt đầu học thẻ. */
    public void reviewed(LocalDate day, long at) {
        if (introducedOn == null) introducedOn = day;
        lastReviewedOn = day;
        lastReviewedAt = at;
    }

    public boolean reviewedOn(LocalDate day) {
        return day.equals(lastReviewedOn);
    }
}
