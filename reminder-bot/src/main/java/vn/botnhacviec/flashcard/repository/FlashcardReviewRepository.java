package vn.botnhacviec.flashcard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.flashcard.domain.FlashcardReview;

import java.util.List;
import java.util.Optional;

public interface FlashcardReviewRepository extends JpaRepository<FlashcardReview, Long> {

    List<FlashcardReview> findByUserIdOrderByIdDesc(Long userId);

    Optional<FlashcardReview> findFirstByUserIdOrderByIdDesc(Long userId);
}
