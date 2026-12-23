package vn.botnhacviec.transferqr.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.transferqr.domain.BankProfile;

public interface BankProfileRepository extends JpaRepository<BankProfile, Long> {
}
