package vn.botnhacviec.bankstatement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankstatement.domain.StatementImport;

import java.util.List;

public interface StatementImportRepository extends JpaRepository<StatementImport, Long> {

    List<StatementImport> findByUserIdOrderByIdDesc(Long userId);
}
