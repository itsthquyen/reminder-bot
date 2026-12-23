package vn.botnhacviec.pomodoro.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.pomodoro.domain.FocusGoal;

public interface FocusGoalRepository extends JpaRepository<FocusGoal, Long> {
}
