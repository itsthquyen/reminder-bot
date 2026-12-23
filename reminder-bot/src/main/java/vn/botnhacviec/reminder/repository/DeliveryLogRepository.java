package vn.botnhacviec.reminder.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.reminder.domain.DeliveryLog;

import java.util.List;

public interface DeliveryLogRepository extends JpaRepository<DeliveryLog, Long> {

    List<DeliveryLog> findByReminderIdOrderByIdAsc(Long reminderId);
}
