package vn.botnhacviec.flashcard.domain;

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
import vn.botnhacviec.flashcard.constants.ReviewGrade;
import vn.botnhacviec.flashcard.dto.CardState;

import java.time.LocalDate;

/** Một lượt ôn, kèm trạng thái trước đó để chấm lại được. */
@Entity
@Table(name = "flashcard_review")
public class FlashcardReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "card_id", nullable = false)
    private Long cardId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private ReviewGrade grade;

    @Column(name = "reviewed_on", nullable = false)
    private LocalDate reviewedOn;

    @Column(name = "before_state", nullable = false, length = 100)
    private String before;

    protected FlashcardReview() {
    }

    public FlashcardReview(Long userId, Long cardId, ReviewGrade grade, LocalDate reviewedOn, CardState before) {
        this.userId = userId;
        this.cardId = cardId;
        this.grade = grade;
        this.reviewedOn = reviewedOn;
        this.before = before.pack();
    }

    public Long getCardId() { return cardId; }

    public ReviewGrade getGrade() { return grade; }

    public void setGrade(ReviewGrade grade) { this.grade = grade; }

    public LocalDate getReviewedOn() { return reviewedOn; }

    public CardState before() {
        return CardState.unpack(before);
    }
}
