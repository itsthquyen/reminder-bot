package vn.botnhacviec.weatheralert.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.weatheralert.domain.WeatherRule;

import java.time.LocalDate;
import java.util.List;

public interface WeatherRuleRepository extends JpaRepository<WeatherRule, Long> {

    List<WeatherRule> findByUserIdOrderById(Long userId);

    /** Giành quyền xem dự báo của ngày này. Trả về 0 nếu đã xem rồi. */
    @Modifying
    @Query("update WeatherRule r set r.lastCheckedOn = :day where r.id = :id and (r.lastCheckedOn is null or r.lastCheckedOn < :day)")
    int claim(@Param("id") long id, @Param("day") LocalDate day);
}
