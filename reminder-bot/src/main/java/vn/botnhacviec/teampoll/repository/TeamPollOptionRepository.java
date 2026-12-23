package vn.botnhacviec.teampoll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teampoll.domain.TeamPollOption;

import java.util.List;

public interface TeamPollOptionRepository extends JpaRepository<TeamPollOption, Long> {

    List<TeamPollOption> findByPollIdOrderById(Long pollId);
}
