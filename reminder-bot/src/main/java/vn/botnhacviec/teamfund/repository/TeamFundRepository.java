package vn.botnhacviec.teamfund.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teamfund.constants.FundStatus;
import vn.botnhacviec.teamfund.domain.TeamFund;

import java.util.List;

public interface TeamFundRepository extends JpaRepository<TeamFund, Long> {

    List<TeamFund> findByWorkspaceIdAndStatusOrderByIdDesc(Long workspaceId, FundStatus status);

    List<TeamFund> findByStatus(FundStatus status);
}
