package vn.botnhacviec.voicereply.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.voicereply.domain.VoiceSetting;

public interface VoiceSettingRepository extends JpaRepository<VoiceSetting, Long> {
}
