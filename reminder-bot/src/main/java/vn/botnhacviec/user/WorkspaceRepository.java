package vn.botnhacviec.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {

    Optional<Workspace> findFirstByOwnerIdAndTypeOrderByIdAsc(Long ownerId, Workspace.Type type);
}
