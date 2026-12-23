package vn.botnhacviec.bankstatement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankstatement.domain.StatementLayout;

public interface StatementLayoutRepository extends JpaRepository<StatementLayout, Long> {

    
}
