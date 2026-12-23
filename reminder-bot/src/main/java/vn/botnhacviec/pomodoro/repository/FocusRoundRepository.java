package vn.botnhacviec.pomodoro.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.pomodoro.domain.FocusRound;

import java.util.List;
import java.util.Optional;

public interface FocusRoundRepository extends JpaRepository<FocusRound, Long> {

    List<FocusRound> findByUserIdAndStartedAtBetweenOrderById(Long userId, long from, long until);

    Optional<FocusRound> findFirstByUserIdOrderByIdDesc(Long userId);
}
