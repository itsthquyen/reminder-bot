package vn.botnhacviec.conversation;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingChoiceRepository extends JpaRepository<PendingChoice, Long> {
}
