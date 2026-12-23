package vn.botnhacviec.teamfund.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.teamfund.domain.TeamFundEntry;

import java.util.List;

public interface TeamFundEntryRepository extends JpaRepository<TeamFundEntry, Long> {

    List<TeamFundEntry> findByFundIdOrderById(Long fundId);
}
