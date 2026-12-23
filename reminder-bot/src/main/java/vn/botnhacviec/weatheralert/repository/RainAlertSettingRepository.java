package vn.botnhacviec.weatheralert.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.weatheralert.domain.RainAlertSetting;

import java.util.List;

public interface RainAlertSettingRepository extends JpaRepository<RainAlertSetting, Long> {

    List<RainAlertSetting> findByEnabledTrue();
}
