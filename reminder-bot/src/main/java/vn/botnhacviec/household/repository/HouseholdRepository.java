package vn.botnhacviec.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.household.domain.Household;

public interface HouseholdRepository extends JpaRepository<Household, Long> {
}
