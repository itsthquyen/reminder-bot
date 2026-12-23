package vn.botnhacviec.flashcard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.flashcard.domain.FlashcardDeck;

import java.util.List;

public interface FlashcardDeckRepository extends JpaRepository<FlashcardDeck, Long> {

    List<FlashcardDeck> findByUserIdOrderByLastUsedAtDescIdDesc(Long userId);
}
