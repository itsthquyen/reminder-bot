package vn.botnhacviec.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.user.domain.Workspace;

import java.util.Optional;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {

    Optional<Workspace> findFirstByOwnerIdAndTypeOrderByIdAsc(Long ownerId, Workspace.Type type);
}
