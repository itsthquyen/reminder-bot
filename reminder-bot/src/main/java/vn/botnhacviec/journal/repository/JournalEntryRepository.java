package vn.botnhacviec.journal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.journal.domain.JournalEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

    Optional<JournalEntry> findByUserIdAndDay(Long userId, LocalDate day);

    List<JournalEntry> findByUserIdOrderByDayDesc(Long userId);

    void deleteByUserId(Long userId);
}
