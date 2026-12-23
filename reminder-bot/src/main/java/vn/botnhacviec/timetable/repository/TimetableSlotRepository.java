package vn.botnhacviec.timetable.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.timetable.domain.TimetableSlot;

import java.time.LocalDate;
import java.util.List;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    List<TimetableSlot> findByUserIdOrderByDayOfWeekAscStartTimeAsc(Long userId);

    @Query("select distinct s.userId from TimetableSlot s")
    List<Long> findUserIds();

    /** Giành quyền nhắc buổi của ngày này. Trả về 0 nếu đã nhắc rồi. */
    @Modifying
    @Query("update TimetableSlot s set s.lastSentOn = :day where s.id = :id and (s.lastSentOn is null or s.lastSentOn < :day)")
    int claim(@Param("id") long id, @Param("day") LocalDate day);
}
