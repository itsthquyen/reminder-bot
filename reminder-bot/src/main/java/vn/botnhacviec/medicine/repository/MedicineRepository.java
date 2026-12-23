package vn.botnhacviec.medicine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.medicine.domain.Medicine;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    List<Medicine> findByUserIdAndActiveTrueOrderById(Long userId);

    Optional<Medicine> findByIdAndUserId(Long id, Long userId);

    Optional<Medicine> findByReminderIdAndActiveTrue(Long reminderId);

    List<Medicine> findByActiveTrueAndEndOnBefore(LocalDate day);
}
