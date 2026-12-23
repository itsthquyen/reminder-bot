package vn.botnhacviec.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.household.domain.HouseholdInvite;

import java.util.List;
import java.util.Optional;

public interface HouseholdInviteRepository extends JpaRepository<HouseholdInvite, Long> {

    Optional<HouseholdInvite> findByCodeHashAndClosedFalse(String codeHash);

    List<HouseholdInvite> findByHouseholdIdAndClosedFalse(Long householdId);
}
