package vn.botnhacviec.pomodoro.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.pomodoro.constants.SessionStatus;
import vn.botnhacviec.pomodoro.domain.FocusSession;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FocusSessionRepository extends JpaRepository<FocusSession, Long> {

    Optional<FocusSession> findFirstByUserIdAndStatusInOrderByIdDesc(Long userId, Collection<SessionStatus> statuses);

    List<FocusSession> findByStatusInAndEndsAtLessThanEqual(Collection<SessionStatus> statuses, long now);

    /** Giành quyền báo hết giờ. Trả về 0 nếu tiến trình khác đã báo. */
    @Modifying(clearAutomatically = true)
    @Query("update FocusSession s set s.endsAt = null where s.id = :id and s.endsAt = :endsAt")
    int claim(@Param("id") long id, @Param("endsAt") long endsAt);
}
