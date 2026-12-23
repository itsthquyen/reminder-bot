package vn.botnhacviec.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.household.domain.HouseholdEntry;

import java.util.List;

public interface HouseholdEntryRepository extends JpaRepository<HouseholdEntry, Long> {

    List<HouseholdEntry> findByHouseholdIdOrderById(Long householdId);
}
