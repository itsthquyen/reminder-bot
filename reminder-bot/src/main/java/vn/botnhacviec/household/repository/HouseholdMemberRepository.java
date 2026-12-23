package vn.botnhacviec.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.household.domain.HouseholdMember;

import java.util.List;
import java.util.Optional;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, Long> {

    List<HouseholdMember> findByUserIdOrderByUsedAtDescIdDesc(Long userId);

    List<HouseholdMember> findByHouseholdIdOrderById(Long householdId);

    Optional<HouseholdMember> findByHouseholdIdAndUserId(Long householdId, Long userId);
}
