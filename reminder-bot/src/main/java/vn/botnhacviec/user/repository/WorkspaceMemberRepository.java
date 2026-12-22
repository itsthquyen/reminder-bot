package vn.botnhacviec.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.user.domain.WorkspaceMember;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, WorkspaceMember.Key> {

    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(Long workspaceId, Long userId);

    List<WorkspaceMember> findByUserId(Long userId);

    List<WorkspaceMember> findByWorkspaceId(Long workspaceId);
}
