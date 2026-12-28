package vn.botnhacviec.messaging.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.messaging.domain.PendingChoice;

public interface PendingChoiceRepository extends JpaRepository<PendingChoice, Long> {
}
