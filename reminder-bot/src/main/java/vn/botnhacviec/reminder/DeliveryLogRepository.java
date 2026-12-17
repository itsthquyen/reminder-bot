package vn.botnhacviec.reminder;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryLogRepository extends JpaRepository<DeliveryLog, Long> {

    List<DeliveryLog> findByReminderIdOrderByIdAsc(Long reminderId);
}
