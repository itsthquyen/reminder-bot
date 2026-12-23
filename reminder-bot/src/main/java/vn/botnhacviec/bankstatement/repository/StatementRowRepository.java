package vn.botnhacviec.bankstatement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.bankstatement.constants.StatementRowState;
import vn.botnhacviec.bankstatement.domain.StatementRow;

import java.util.List;

public interface StatementRowRepository extends JpaRepository<StatementRow, Long> {

    List<StatementRow> findByImportIdOrderByRowNo(Long importId);

    /** Dòng cùng dấu vết đã ghi ở lần nhập trước. */
    boolean existsByFingerprintAndState(String fingerprint, StatementRowState state);
}
