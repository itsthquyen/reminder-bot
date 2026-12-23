package vn.botnhacviec.flashcard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.flashcard.domain.Flashcard;

import java.util.List;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    List<Flashcard> findByUserIdOrderById(Long userId);

    List<Flashcard> findByDeckIdOrderById(Long deckId);
}
