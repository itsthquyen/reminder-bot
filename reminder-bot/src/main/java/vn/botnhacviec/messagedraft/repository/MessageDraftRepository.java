package vn.botnhacviec.messagedraft.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.messagedraft.domain.MessageDraft;

import java.util.List;

public interface MessageDraftRepository extends JpaRepository<MessageDraft, Long> {

    List<MessageDraft> findByUserIdOrderByIdDesc(Long userId);
}
