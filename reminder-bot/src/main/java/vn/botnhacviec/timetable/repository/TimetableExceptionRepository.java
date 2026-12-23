package vn.botnhacviec.timetable.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.timetable.domain.TimetableException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimetableExceptionRepository extends JpaRepository<TimetableException, Long> {

    List<TimetableException> findByUserIdAndUntilOnGreaterThanEqualOrderById(Long userId, LocalDate day);

    Optional<TimetableException> findFirstByUserIdAndSkippedTrueOrderByIdDesc(Long userId);

    void deleteByUserId(Long userId);
}
