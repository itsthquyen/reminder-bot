package vn.botnhacviec.teamfund.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teamfund.domain.TeamFundLog;

import java.util.List;

public interface TeamFundLogRepository extends JpaRepository<TeamFundLog, Long> {

    List<TeamFundLog> findByFundIdOrderByIdDesc(Long fundId);
}
