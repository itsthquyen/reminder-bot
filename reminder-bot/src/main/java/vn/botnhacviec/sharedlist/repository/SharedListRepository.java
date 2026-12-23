package vn.botnhacviec.sharedlist.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.sharedlist.domain.SharedList;

import java.util.Optional;

public interface SharedListRepository extends JpaRepository<SharedList, Long> {

    Optional<SharedList> findFirstByWorkspaceIdAndClosedFalseOrderByIdDesc(Long workspaceId);

    Optional<SharedList> findFirstByHouseholdIdAndClosedFalseOrderByIdDesc(Long householdId);
}
