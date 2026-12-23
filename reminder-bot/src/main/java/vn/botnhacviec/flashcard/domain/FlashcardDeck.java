package vn.botnhacviec.flashcard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.flashcard.constants.FlashcardConstants;

/** Một bộ thẻ. */
@Entity
@Table(name = "flashcard_deck")
public class FlashcardDeck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "new_per_day", nullable = false)
    private int newPerDay = FlashcardConstants.NEW_PER_DAY;

    @Column(nullable = false)
    private boolean paused;

    @Column(nullable = false)
    private boolean reversed;

    @Column(name = "last_used_at", nullable = false)
    private long lastUsedAt;

    protected FlashcardDeck() {
    }

    public FlashcardDeck(Long userId, String name, long lastUsedAt) {
        this.userId = userId;
        this.name = name;
        this.lastUsedAt = lastUsedAt;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public int getNewPerDay() { return newPerDay; }

    public void setNewPerDay(int newPerDay) { this.newPerDay = newPerDay; }

    public boolean isPaused() { return paused; }

    public void setPaused(boolean paused) { this.paused = paused; }

    public boolean isReversed() { return reversed; }

    public void setReversed(boolean reversed) { this.reversed = reversed; }

    public void setLastUsedAt(long lastUsedAt) { this.lastUsedAt = lastUsedAt; }
}
