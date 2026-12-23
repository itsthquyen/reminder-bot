package vn.botnhacviec.teampoll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teampoll.constants.PollStatus;
import vn.botnhacviec.teampoll.domain.TeamPoll;

import java.util.List;
import java.util.Optional;

public interface TeamPollRepository extends JpaRepository<TeamPoll, Long> {

    Optional<TeamPoll> findFirstByWorkspaceIdOrderByIdDesc(Long workspaceId);

    List<TeamPoll> findByWorkspaceIdAndStatusOrderByIdDesc(Long workspaceId, PollStatus status);

    List<TeamPoll> findByStatusAndCloseAtLessThanEqual(PollStatus status, long now);
}
