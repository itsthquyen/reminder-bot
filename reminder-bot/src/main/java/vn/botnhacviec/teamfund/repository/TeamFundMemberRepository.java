package vn.botnhacviec.teamfund.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teamfund.domain.TeamFundMember;

import java.util.List;

public interface TeamFundMemberRepository extends JpaRepository<TeamFundMember, Long> {

    List<TeamFundMember> findByFundIdOrderById(Long fundId);
}
