package vn.botnhacviec.bankstatement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankstatement.domain.StatementRule;

import java.util.List;

public interface StatementRuleRepository extends JpaRepository<StatementRule, Long> {

    List<StatementRule> findByUserId(Long userId);
}
