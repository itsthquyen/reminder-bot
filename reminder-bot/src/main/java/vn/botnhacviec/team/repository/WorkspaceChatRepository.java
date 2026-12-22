package vn.botnhacviec.team.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.team.domain.WorkspaceChat;

import java.util.List;
import java.util.Optional;

public interface WorkspaceChatRepository extends JpaRepository<WorkspaceChat, Long> {

    Optional<WorkspaceChat> findByChannelAndExternalChatId(Channel channel, String externalChatId);

    Optional<WorkspaceChat> findFirstByWorkspaceIdAndActiveTrueOrderByIdAsc(Long workspaceId);

    List<WorkspaceChat> findByActiveTrue();
}
