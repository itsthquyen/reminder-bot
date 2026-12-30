package vn.botnhacviec.insight.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.botnhacviec.insight.domain.MoneyAlertSetting;

import java.time.LocalDate;
import java.util.List;

public interface MoneyAlertSettingRepository extends JpaRepository<MoneyAlertSetting, Long> {

    List<MoneyAlertSetting> findByWeeklyDay(int weeklyDay);

    List<MoneyAlertSetting> findByUnusualTrueAndUnusualNowTrue();

    List<MoneyAlertSetting> findByMonthlyOnTrue();

    /** Giành quyền gửi tổng kết của ngày này. Trả về 0 nếu tiến trình khác đã gửi. */
    @Modifying
    @Query("update MoneyAlertSetting s set s.lastWeeklyOn = :day where s.userId = :userId and (s.lastWeeklyOn is null or s.lastWeeklyOn < :day)")
    int claimWeekly(@Param("userId") long userId, @Param("day") LocalDate day);

    /** Như trên, cho tổng kết tháng. */
    @Modifying
    @Query("update MoneyAlertSetting s set s.lastMonthlyOn = :day where s.userId = :userId and (s.lastMonthlyOn is null or s.lastMonthlyOn < :day)")
    int claimMonthly(@Param("userId") long userId, @Param("day") LocalDate day);
}
