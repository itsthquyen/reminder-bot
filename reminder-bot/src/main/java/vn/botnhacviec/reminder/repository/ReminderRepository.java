package vn.botnhacviec.reminder.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.reminder.domain.Reminder;

import java.time.Instant;
import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    /**
     * Lấy các nhắc đến hạn và KHÓA chúng. Lock timeout -2 = SKIP LOCKED: nếu chạy nhiều server,
     * mỗi server lấy những dòng chưa bị server khác khóa → không gửi trùng.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select r from Reminder r where r.status = :status and r.fireAt <= :now order by r.fireAt asc, r.id asc")
    List<Reminder> lockDue(@Param("status") Reminder.Status status, @Param("now") Instant now, Limit limit);

    /** Đưa các nhắc bị kẹt ở SENDING (server tắt giữa chừng) về PENDING. */
    @Modifying
    @Query("update Reminder r set r.status = :pending, r.claimedAt = null "
            + "where r.status = :sending and r.claimedAt < :before")
    int releaseStuck(@Param("sending") Reminder.Status sending, @Param("pending") Reminder.Status pending,
                     @Param("before") Instant before);

    /** Nhắc cá nhân sắp tới (không gồm nhắc sinh ra từ việc nhóm — xem bằng /cuatoi). */
    @Query("select r from Reminder r where r.userId = :userId and r.status = :status and r.groupTaskId is null "
            + "order by r.eventAt asc, r.id asc")
    List<Reminder> findPersonal(@Param("userId") Long userId, @Param("status") Reminder.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reminder r where r.id = :id and r.userId = :userId and r.groupTaskId is null")
    java.util.Optional<Reminder> lockPersonal(@Param("id") long id, @Param("userId") Long userId);

    List<Reminder> findByGroupTaskIdAndStatus(Long groupTaskId, Reminder.Status status);

    /** Cho lịch: nhắc cá nhân trong khoảng, hoặc nhắc lặp còn hiệu lực (sẽ được mở rộng thành các lần). */
    @Query("select r from Reminder r where r.userId = :userId and r.groupTaskId is null and ("
            + "(r.recurrence is null and r.eventAt >= :from and r.eventAt < :to and r.status in :shown)"
            + " or (r.recurrence is not null and r.status = :pending)"
            + ") order by r.eventAt asc")
    List<Reminder> findForCalendar(@Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to,
                                   @Param("shown") java.util.Collection<Reminder.Status> shown,
                                   @Param("pending") Reminder.Status pending);

    @Modifying
    @Query("update Reminder r set r.status = :to where r.groupTaskId = :taskId and r.status = :from")
    int updateStatusForTask(@Param("taskId") Long taskId, @Param("from") Reminder.Status from,
                            @Param("to") Reminder.Status to);

    @Modifying
    @Query("update Reminder r set r.userId = :to where r.userId = :from")
    int moveUser(@Param("from") Long from, @Param("to") Long to);

    @Modifying
    @Query("update Reminder r set r.workspaceId = :to where r.workspaceId = :from")
    int moveWorkspace(@Param("from") Long from, @Param("to") Long to);

    long countByUserIdAndStatus(Long userId, Reminder.Status status);

    long countByUserIdAndStatusAndRecurrenceIsNotNull(Long userId, Reminder.Status status);

    @Query("select r from Reminder r where r.userId = :userId and r.status = :status "
            + "and r.eventAt >= :from and r.eventAt < :to order by r.eventAt asc, r.id asc")
    List<Reminder> findInRange(@Param("userId") Long userId, @Param("status") Reminder.Status status,
                               @Param("from") Instant from, @Param("to") Instant to);
}
