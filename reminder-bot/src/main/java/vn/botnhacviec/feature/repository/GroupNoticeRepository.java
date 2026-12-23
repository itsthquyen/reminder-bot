package vn.botnhacviec.feature.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.feature.domain.GroupNotice;

import java.util.List;

public interface GroupNoticeRepository extends JpaRepository<GroupNotice, Long> {

    List<GroupNotice> findBySentFalseAndFireAtLessThanEqual(long now);
}
