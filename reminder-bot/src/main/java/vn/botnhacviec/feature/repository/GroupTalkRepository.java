package vn.botnhacviec.feature.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.feature.domain.GroupTalk;

public interface GroupTalkRepository extends JpaRepository<GroupTalk, Long> {
}
