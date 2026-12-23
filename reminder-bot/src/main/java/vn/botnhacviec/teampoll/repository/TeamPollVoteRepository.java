package vn.botnhacviec.teampoll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teampoll.domain.TeamPollVote;

import java.util.List;

public interface TeamPollVoteRepository extends JpaRepository<TeamPollVote, Long> {

    List<TeamPollVote> findByPollIdOrderById(Long pollId);

    List<TeamPollVote> findByPollIdAndUserId(Long pollId, Long userId);
}
