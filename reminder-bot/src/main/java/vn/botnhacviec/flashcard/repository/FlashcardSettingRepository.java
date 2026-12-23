package vn.botnhacviec.flashcard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.flashcard.domain.FlashcardSetting;

public interface FlashcardSettingRepository extends JpaRepository<FlashcardSetting, Long> {
}
