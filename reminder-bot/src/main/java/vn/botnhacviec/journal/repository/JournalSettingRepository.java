package vn.botnhacviec.journal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.journal.domain.JournalSetting;

import java.util.List;

public interface JournalSettingRepository extends JpaRepository<JournalSetting, Long> {

    List<JournalSetting> findByAskAtIsNotNull();
}
