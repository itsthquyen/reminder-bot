package vn.botnhacviec.weatheralert.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.weatheralert.domain.RainAlertTime;

import java.time.LocalDate;
import java.util.List;

public interface RainAlertTimeRepository extends JpaRepository<RainAlertTime, Long> {

    List<RainAlertTime> findByUserIdOrderByAt(Long userId);

    void deleteByUserIdAndLabel(Long userId, RainAlertTime.Label label);

    @Modifying
    @Query("update RainAlertTime t set t.lastSentOn = :day where t.id = :id and (t.lastSentOn is null or t.lastSentOn < :day)")
    int claim(@Param("id") long id, @Param("day") LocalDate day);
}
