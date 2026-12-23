package vn.botnhacviec.healthmetric.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.healthmetric.domain.HealthSetting;

public interface HealthSettingRepository extends JpaRepository<HealthSetting, Long> {
}
