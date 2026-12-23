package vn.botnhacviec.medicine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.medicine.constants.DoseStatus;
import vn.botnhacviec.medicine.domain.DoseLog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DoseLogRepository extends JpaRepository<DoseLog, Long> {

    Optional<DoseLog> findFirstByMedicineIdAndStatusAndDueAtGreaterThanEqualOrderByDueAtDesc(Long medicineId, DoseStatus status, long since);

    Optional<DoseLog> findByMedicineIdAndDueAt(Long medicineId, long dueAt);

    List<DoseLog> findByMedicineIdInAndDueAtBetweenOrderByDueAt(Collection<Long> medicineIds, long from, long until);

    void deleteByMedicineIdIn(Collection<Long> medicineIds);
}
