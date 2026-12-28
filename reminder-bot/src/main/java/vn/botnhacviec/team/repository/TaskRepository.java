package vn.botnhacviec.team.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.team.domain.Task;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Task t where t.id=:id")
    Optional<Task> lockTask(@Param("id") long id);

    List<Task> findByWorkspaceIdAndStatusOrderByDeadlineAscIdAsc(Long workspaceId, Task.Status status);

    List<Task> findByWorkspaceIdAndStatusAndDoneAtAfterOrderByDoneAtDesc(Long workspaceId, Task.Status status, Instant after);

    List<Task> findByAssigneeIdAndStatusOrderByDeadlineAscIdAsc(Long assigneeId, Task.Status status);

    @Query("select t from Task t where t.status = :status and t.deadline < :now and t.overdueNotifiedAt is null")
    List<Task> findNewlyOverdue(@Param("status") Task.Status status, @Param("now") Instant now);

    @Modifying
    @Query("update Task t set t.assigneeId = :to where t.assigneeId = :from")
    int reassignAll(@Param("from") Long from, @Param("to") Long to);
}
