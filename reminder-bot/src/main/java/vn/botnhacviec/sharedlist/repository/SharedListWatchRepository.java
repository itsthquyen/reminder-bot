package vn.botnhacviec.sharedlist.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.sharedlist.domain.SharedListWatch;

import java.util.List;
import java.util.Optional;

public interface SharedListWatchRepository extends JpaRepository<SharedListWatch, Long> {

    List<SharedListWatch> findByHouseholdId(Long householdId);

    Optional<SharedListWatch> findByHouseholdIdAndUserId(Long householdId, Long userId);
}
