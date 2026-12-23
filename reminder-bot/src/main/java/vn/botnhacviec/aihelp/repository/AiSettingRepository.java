package vn.botnhacviec.aihelp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.aihelp.domain.AiSetting;

public interface AiSettingRepository extends JpaRepository<AiSetting, Long> {
}
