package vn.botnhacviec.conversation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.conversation.domain.PendingChoice;

public interface PendingChoiceRepository extends JpaRepository<PendingChoice, Long> {
}
